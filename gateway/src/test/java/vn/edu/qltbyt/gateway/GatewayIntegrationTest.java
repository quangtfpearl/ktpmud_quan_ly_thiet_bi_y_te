package vn.edu.qltbyt.gateway;

import com.fasterxml.jackson.databind.ObjectMapper;
import java.net.URI;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.*;
import java.util.concurrent.atomic.AtomicInteger;
import jakarta.servlet.http.*;
import org.apache.catalina.startup.Tomcat;
import org.apache.catalina.connector.Connector;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.junit.jupiter.api.*;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.server.LocalServerPort;
import org.springframework.http.*;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.client.NoOpResponseErrorHandler;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
@TestMethodOrder(MethodOrderer.OrderAnnotation.class)
class GatewayIntegrationTest {
    static final AtomicInteger calls=new AtomicInteger();
    static final Tomcat backend=stub();
    static int backendPort(){return backend.getConnector().getLocalPort();}
    static Tomcat stub(){try{
        Tomcat s=new Tomcat();String directory=Files.createTempDirectory("qltbyt-gateway-stub-").toString();s.setBaseDir(directory);
        Connector connector=new Connector("org.apache.coyote.http11.Http11Nio2Protocol");connector.setPort(0);connector.setProperty("address","127.0.0.1");s.getService().addConnector(connector);
        var ctx=s.addContext("",directory);
        Tomcat.addServlet(ctx,"echo",new HttpServlet(){@Override protected void service(HttpServletRequest request,HttpServletResponse response)throws java.io.IOException{
            calls.incrementAndGet();String path=request.getRequestURI();int status=path.endsWith("unauthorized")?401:path.endsWith("conflict")?409:path.endsWith("redirect")?302:200;
            Map<String,Object> echo=new HashMap<>();echo.put("path",path);echo.put("query",request.getQueryString());echo.put("method",request.getMethod());echo.put("authorization",request.getHeader("Authorization"));echo.put("cookie",request.getHeader("Cookie"));echo.put("forwarded",request.getHeader("Forwarded"));echo.put("xForwardedHost",request.getHeader("X-Forwarded-Host"));echo.put("body",new String(request.getInputStream().readAllBytes(),StandardCharsets.UTF_8));
            byte[] bytes=path.equals("/")?"<html>Stub web UI</html>".getBytes(StandardCharsets.UTF_8):new ObjectMapper().writeValueAsBytes(echo);
            response.setStatus(status);response.setContentType(path.equals("/")?"text/html":"application/json");if(status==302)response.setHeader("Location","http://127.0.0.1:"+request.getLocalPort()+"/must-not-follow");if(path.endsWith("set-cookie"))response.setHeader("Set-Cookie","upstream-fixture=demo; Path=/");response.getOutputStream().write(bytes);
        }});ctx.addServletMappingDecoded("/*","echo");s.start();return s;
    }catch(Exception ex){throw new ExceptionInInitializerError(ex);}}
    @DynamicPropertySource static void properties(DynamicPropertyRegistry r){r.add("app.backend-url",()->"http://127.0.0.1:"+backendPort());}
    @LocalServerPort int port;
    ResponseEntity<String> send(String path,String method,String body)throws Exception{
        try(var client=HttpClients.custom().disableRedirectHandling().disableAutomaticRetries().disableCookieManagement().build()){
            var factory=new HttpComponentsClientHttpRequestFactory(client);factory.setConnectTimeout(java.time.Duration.ofSeconds(3));factory.setReadTimeout(java.time.Duration.ofSeconds(8));var rest=new RestTemplate(factory);rest.setErrorHandler(new NoOpResponseErrorHandler());
            var headers=new HttpHeaders();headers.setBearerAuth("gateway-test-only");headers.add("Cookie","session=untrusted");headers.add("Forwarded","host=evil.example");headers.add("X-Forwarded-Host","evil.example");headers.setContentType(MediaType.APPLICATION_JSON);
            return rest.exchange(URI.create("http://127.0.0.1:"+port+path),HttpMethod.valueOf(method),new HttpEntity<>(body,headers),String.class);
        }
    }
    @Test @Order(1) void proxiesApiBodyQueryBearerAndMethodsWithoutChangingPayload()throws Exception{
        for(String method:List.of("GET","POST","PUT","PATCH","DELETE")){
            String body=method.equals("GET")?"":"{\"version\":4}";
            var response=send("/api/v1/echo?q=a%20b&page=2",method,body);assertThat(response.getStatusCode().value()).isEqualTo(200);
            Map echo=new ObjectMapper().readValue(response.getBody(),Map.class);assertThat(echo).containsEntry("path","/api/v1/echo").containsEntry("method",method).containsEntry("query","q=a%20b&page=2").containsEntry("authorization","Bearer gateway-test-only").containsEntry("body",body).containsEntry("cookie",null);
            assertThat(String.valueOf(echo.get("forwarded"))).doesNotContain("evil");assertThat(String.valueOf(echo.get("xForwardedHost"))).doesNotContain("evil");assertThat(response.getHeaders().getFirst("X-QLTBYT-Gateway")).isEqualTo("1");
        }
    }
    @Test @Order(1) void proxiesOnlyExplicitGetWebAssets()throws Exception{
        assertThat(send("/","GET","").getBody()).contains("Stub web UI");assertThat(send("/assets/app.js","GET","").getStatusCode().value()).isEqualTo(200);
        for(String path:List.of("/private.txt","/.env.local","/swagger-ui/index.html","/v3/api-docs","/actuator/gateway/routes")){
            int before=calls.get();assertThat(send(path,"GET","").getStatusCode().value()).isEqualTo(404);assertThat(calls.get()).isEqualTo(before);
        }
        int before=calls.get();assertThat(send("/assets/app.js","POST","{}").getStatusCode().value()).isBetween(400,499);assertThat(calls.get()).isEqualTo(before);
    }
    @Test @Order(1) void preservesBackendErrorsAndDoesNotFollowRedirectsOrRetry()throws Exception{
        assertThat(send("/api/v1/unauthorized","GET","").getStatusCode().value()).isEqualTo(401);assertThat(send("/api/v1/conflict","POST","{}").getStatusCode().value()).isEqualTo(409);
        int before=calls.get();assertThat(send("/api/v1/redirect","POST","{}").getStatusCode().value()).isEqualTo(302);assertThat(calls.get()).isEqualTo(before+1);
    }
    @Test @Order(1) void healthIsLocalAndMockIsAbsentByDefault()throws Exception{
        int before=calls.get();assertThat(send("/actuator/health","GET","").getBody()).contains("UP");assertThat(send("/mock/equipments","GET","").getStatusCode().value()).isEqualTo(404);assertThat(calls.get()).isEqualTo(before);
    }
    @Test @Order(1) void proxyDoesNotShareUpstreamCookiesBetweenUsers()throws Exception{
        assertThat(send("/api/v1/set-cookie","GET","").getStatusCode().value()).isEqualTo(200);
        var response=send("/api/v1/echo","GET","");Map echo=new ObjectMapper().readValue(response.getBody(),Map.class);assertThat(echo).containsEntry("cookie",null);
    }
    @Test @Order(1) void rejectsUnsafeTargetsAndCloudMockCombination(){
        for(String target:List.of("file:///etc/passwd","http://user:password@example.test","http://example.test/api","http://example.test?url=other","http://example.test#fragment"))assertThatThrownBy(()->GatewayRoutes.destination(target,false,false)).isInstanceOf(IllegalArgumentException.class);
        assertThatThrownBy(()->GatewayRoutes.destination("http://127.0.0.1:8080",true,true)).isInstanceOf(IllegalStateException.class);
    }
    @Test @Order(100) void backendUnavailableReturnsSanitized502()throws Exception{
        backend.stop();var response=send("/api/v1/equipments","GET","");assertThat(response.getStatusCode().value()).isEqualTo(502);assertThat(response.getBody()).contains("UPSTREAM_UNAVAILABLE").doesNotContain("java.net","stackTrace","password");
    }
    @AfterAll static void stop()throws Exception{backend.stop();backend.destroy();}
}
