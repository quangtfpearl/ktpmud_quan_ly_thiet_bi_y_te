package vn.edu.qltbyt.gateway;

import java.net.URI;
import java.time.Duration;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.web.client.RestClientCustomizer;
import org.springframework.context.annotation.*;
import org.springframework.core.env.Environment;
import org.springframework.http.*;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.apache.hc.client5.http.impl.classic.CloseableHttpClient;
import org.apache.hc.client5.http.impl.classic.HttpClients;
import org.springframework.boot.web.embedded.tomcat.TomcatServletWebServerFactory;
import org.springframework.boot.web.server.WebServerFactoryCustomizer;
import org.springframework.web.servlet.function.*;
import static org.springframework.web.servlet.function.RequestPredicates.*;
import static org.springframework.cloud.gateway.server.mvc.handler.GatewayRouterFunctions.route;
import static org.springframework.cloud.gateway.server.mvc.handler.HandlerFunctions.http;
import static org.springframework.cloud.gateway.server.mvc.filter.BeforeFilterFunctions.uri;

@Configuration
public class GatewayRoutes {
    static URI destination(String raw,boolean mock,boolean cloud){
        if(mock&&cloud)throw new IllegalStateException("Mock profile must not run with cloud profile.");
        try{
            URI u=URI.create(raw);
            if(!Set.of("http","https").contains(u.getScheme())||u.getHost()==null||u.getUserInfo()!=null||u.getQuery()!=null||u.getFragment()!=null||!(u.getPath().isEmpty()||u.getPath().equals("/")))throw new IllegalArgumentException();
            return u;
        }catch(RuntimeException ex){throw new IllegalArgumentException("BACKEND_URL must be an HTTP(S) origin without credentials, query, fragment or path.");}
    }
    @Bean RouterFunction<ServerResponse> routes(@Value("${app.backend-url}") String target,Environment env){
        URI backend=destination(target,Arrays.asList(env.getActiveProfiles()).contains("mock"),Arrays.asList(env.getActiveProfiles()).contains("cloud"));
        RequestPredicate api=path("/api/v1/**").and(methods(HttpMethod.GET,HttpMethod.POST,HttpMethod.PUT,HttpMethod.PATCH,HttpMethod.DELETE,HttpMethod.OPTIONS));
        RequestPredicate web=GET("/").or(GET("/index.html")).or(GET("/favicon.svg")).or(GET("/assets/**"));
        return route("qltbyt-backend")
            .route(api.or(web),http())
            .before(uri(backend.toString()))
            .onError(Exception.class,(ex,request)->ServerResponse.status(HttpStatus.BAD_GATEWAY).contentType(MediaType.APPLICATION_JSON)
                .body(Map.of("code","UPSTREAM_UNAVAILABLE","message","Không kết nối được backend. Vui lòng thử lại sau.","fieldErrors",Map.of())))
            .build();
    }
    @Bean(destroyMethod="close") CloseableHttpClient proxyClient(){return HttpClients.custom().disableAutomaticRetries().disableRedirectHandling().disableCookieManagement().disableAuthCaching().build();}
    @Bean RestClientCustomizer gatewayHttpClient(CloseableHttpClient client){
        var factory=new HttpComponentsClientHttpRequestFactory(client);factory.setConnectTimeout(Duration.ofSeconds(3));factory.setReadTimeout(Duration.ofSeconds(30));
        return builder->builder.requestFactory(factory);
    }
    @Bean WebServerFactoryCustomizer<TomcatServletWebServerFactory> nio2Connector(){return factory->factory.setProtocol("org.apache.coyote.http11.Http11Nio2Protocol");}
}
