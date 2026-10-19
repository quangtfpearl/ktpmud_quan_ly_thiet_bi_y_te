package vn.edu.qltbyt;

import java.io.IOException;
import java.util.*;
import java.util.concurrent.*;
import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;
import org.junit.jupiter.api.*;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.web.client.TestRestTemplate;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.web.client.RestTemplateBuilder;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.http.client.HttpComponentsClientHttpRequestFactory;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.http.*;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.test.context.DynamicPropertyRegistry;
import org.springframework.test.context.DynamicPropertySource;
import static org.assertj.core.api.Assertions.*;

@SpringBootTest(webEnvironment=SpringBootTest.WebEnvironment.RANDOM_PORT)
@Import(BackendIntegrationTest.HttpConfig.class)
class BackendIntegrationTest {
    @TestConfiguration(proxyBeanMethods=false)
    static class HttpConfig {
        @Bean RestTemplateBuilder restTemplateBuilder() { return new RestTemplateBuilder().requestFactory(HttpComponentsClientHttpRequestFactory.class); }
    }
    private static final String PASSWORD="Test-Only-Strong-Password-2026";
    private static final EmbeddedPostgres POSTGRES=startPostgres();
    @Autowired TestRestTemplate http;
    @Autowired JdbcTemplate jdbc;
    private static EmbeddedPostgres startPostgres() {
        try { return EmbeddedPostgres.builder().setPort(0).start(); }
        catch(IOException ex) { throw new ExceptionInInitializerError(ex); }
    }
    @DynamicPropertySource static void properties(DynamicPropertyRegistry registry) {
        registry.add("spring.datasource.url",() -> POSTGRES.getJdbcUrl("postgres","postgres"));
        registry.add("spring.datasource.username",() -> "postgres");
        registry.add("spring.datasource.password",() -> "");
        registry.add("app.jwt-secret",() -> "test-only-signing-key-longer-than-thirty-two-bytes");
        registry.add("app.demo-enabled",() -> true);
        registry.add("app.demo-password",() -> PASSWORD);
        registry.add("server.address",() -> "127.0.0.1");
    }
    @BeforeEach void reset() {
        jdbc.update("DELETE FROM auth_refresh_tokens"); jdbc.update("DELETE FROM user_devices");
        jdbc.update("DELETE FROM repairs"); jdbc.update("DELETE FROM repair_requests"); jdbc.update("DELETE FROM equipment_users");
        jdbc.update("UPDATE equipments SET status='DANG_SU_DUNG',version=0"); jdbc.update("UPDATE users SET is_active=true");
    }
    private Map login(String name) {
        var response=http.postForEntity("/api/v1/auth/login",Map.of("username",name,"password",PASSWORD),Map.class);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.OK); return response.getBody();
    }
    private String token(String user) { return (String)login(user).get("accessToken"); }
    private ResponseEntity<Map> call(HttpMethod method,String route,Object body,String token) {
        var headers=new HttpHeaders(); headers.setContentType(MediaType.APPLICATION_JSON);
        if(token!=null) headers.setBearerAuth(token);
        return http.exchange(route,method,new HttpEntity<>(body,headers),Map.class);
    }
    private long id(String table,String code) { return jdbc.queryForObject("SELECT id FROM "+table+" WHERE code=?",Long.class,code); }
    private Map<String,Object> equipment(String code) {
        return new HashMap<>(Map.of("code",code,"title","Máy kiểm thử","departmentId",id("departments","KHOA-A"),"deviceId",id("devices","DEV-DEMO")));
    }
    private long createEquipment(String admin) {
        var result=call(HttpMethod.POST,"/api/v1/equipments",equipment("TEST-"+UUID.randomUUID()),admin);
        assertThat(result.getStatusCode()).isEqualTo(HttpStatus.CREATED); return ((Number)result.getBody().get("id")).longValue();
    }
    private Map report(long equipment,String token) {
        var response=call(HttpMethod.POST,"/api/v1/repair-requests",Map.of("equipmentId",equipment,"issueDescription","Màn hình không lên","priority","CAO"),token);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED); return response.getBody();
    }
    @Test void migratesAllSourceTablesOnRealPostgres() {
        assertThat(jdbc.queryForObject("SELECT version()",String.class)).contains("PostgreSQL");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM information_schema.tables WHERE table_schema='public' AND table_type='BASE TABLE'",Integer.class)).isEqualTo(31);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM flyway_schema_history WHERE success",Integer.class)).isEqualTo(2);
    }
    @Test void validatesAuthenticationWithoutExposingCredentials() {
        assertThat(call(HttpMethod.GET,"/api/v1/equipments",null,null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(call(HttpMethod.GET,"/api/v1/equipments",null,"invalid-token").getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(http.postForEntity("/api/v1/auth/login",Map.of("username","admin","password","wrong"),Map.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        Map profile=call(HttpMethod.GET,"/api/v1/auth/me",null,token("admin")).getBody();
        assertThat(profile).doesNotContainKeys("password","tokenHash");
    }
    @Test void enforcesDepartmentScopeOnListsDetailsAndHistory() {
        String staff=token("staff"); long other=id("equipments","EQ-DEMO-B");
        var list=call(HttpMethod.GET,"/api/v1/equipments?departmentId="+id("departments","KHOA-B"),null,staff);
        assertThat((List)list.getBody().get("items")).isEmpty();
        assertThat(call(HttpMethod.GET,"/api/v1/equipments/"+other,null,staff).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(call(HttpMethod.GET,"/api/v1/equipments/"+other+"/history",null,staff).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(call(HttpMethod.POST,"/api/v1/repair-requests",Map.of("equipmentId",other,"issueDescription","Báo ngoài khoa"),staff).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(call(HttpMethod.POST,"/api/v1/equipments",equipment("ILLEGAL"),staff).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
    @Test void createsPersistsAndValidatesEquipment() {
        String admin=token("admin"); var input=equipment("TEST-"+UUID.randomUUID());
        assertThat(call(HttpMethod.POST,"/api/v1/equipments",input,admin).getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(jdbc.queryForObject("SELECT title FROM equipments WHERE code=?",String.class,input.get("code"))).isEqualTo(input.get("title"));
        assertThat(call(HttpMethod.POST,"/api/v1/equipments",input,admin).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        input.put("code","BAD-"+UUID.randomUUID()); input.put("importPrice",-1);
        assertThat(call(HttpMethod.POST,"/api/v1/equipments",input,admin).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        input.remove("importPrice"); input.put("deviceId",2147483647);
        assertThat(call(HttpMethod.POST,"/api/v1/equipments",input,admin).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(call(HttpMethod.GET,"/api/v1/equipments?size=0",null,admin).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
    @Test void rejectsStaleEquipmentUpdatesAndDirectDepartmentChange() {
        String admin=token("admin"); long equipment=createEquipment(admin);
        Map current=call(HttpMethod.GET,"/api/v1/equipments/"+equipment,null,admin).getBody();
        var input=equipment((String)current.get("code")); input.put("version",0);
        assertThat(call(HttpMethod.PUT,"/api/v1/equipments/"+equipment,input,admin).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.PUT,"/api/v1/equipments/"+equipment,input,admin).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        input.put("version",1); input.put("departmentId",id("departments","KHOA-B"));
        assertThat(call(HttpMethod.PUT,"/api/v1/equipments/"+equipment,input,admin).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
    @Test void completesRepairWorkflowWithCorrectActorStateAndHistory() {
        String admin=token("admin"), staff=token("staff"), tech=token("technician"); long equipment=createEquipment(admin);
        Map reported=report(equipment,staff); long request=((Number)reported.get("id")).longValue();
        assertThat(((Number)reported.get("requestedByUserId")).longValue()).isEqualTo(jdbc.queryForObject("SELECT id FROM users WHERE username='staff'",Long.class));
        assertThat(call(HttpMethod.POST,"/api/v1/repair-requests",Map.of("equipmentId",equipment,"issueDescription","Trùng yêu cầu"),staff).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.POST,"/api/v1/repair-requests/"+request+"/accept",null,staff).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        var accepted=call(HttpMethod.POST,"/api/v1/repair-requests/"+request+"/accept",null,tech);
        assertThat(accepted.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.POST,"/api/v1/repair-requests/"+request+"/accept",null,tech).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        Map<String,Object> completion=new HashMap<>(Map.of("version",1,"repairCost",125000,"repairDetails","Thay bộ nguồn","resultStatus","PHUC_HOI"));
        completion.put("completedAt","2000-01-01T00:00:00Z");
        assertThat(call(HttpMethod.POST,"/api/v1/repair-requests/"+request+"/complete",completion,tech).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(jdbc.queryForObject("SELECT status FROM repair_requests WHERE id=?",String.class,request)).isEqualTo("DANG_SUA");
        completion.remove("completedAt");
        assertThat(call(HttpMethod.POST,"/api/v1/repair-requests/"+request+"/complete",completion,tech).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(jdbc.queryForObject("SELECT status FROM equipments WHERE id=?",String.class,equipment)).isEqualTo("DANG_SU_DUNG");
        Map history=call(HttpMethod.GET,"/api/v1/equipments/"+equipment+"/history",null,staff).getBody();
        assertThat((List)history.get("repairs")).hasSize(1);
    }
    @Test void unsuccessfulRepairDoesNotMarkEquipmentAsWorking() {
        String admin=token("admin"),tech=token("technician"); long equipment=createEquipment(admin);
        long request=((Number)report(equipment,admin).get("id")).longValue();
        call(HttpMethod.POST,"/api/v1/repair-requests/"+request+"/accept",null,tech);
        assertThat(call(HttpMethod.POST,"/api/v1/repair-requests/"+request+"/complete",Map.of("version",1,"repairCost",0,"repairDetails","Cần thay linh kiện","resultStatus","CHUA_PHUC_HOI"),tech).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(jdbc.queryForObject("SELECT status FROM equipments WHERE id=?",String.class,equipment)).isEqualTo("HONG");
    }
    @Test void acceptsOnlyOnceUnderConcurrentRequests() throws Exception {
        String admin=token("admin"),tech=token("technician"); long request=((Number)report(createEquipment(admin),admin).get("id")).longValue();
        try(var executor=Executors.newFixedThreadPool(2)) {
            Callable<Integer> action=() -> call(HttpMethod.POST,"/api/v1/repair-requests/"+request+"/accept",null,tech).getStatusCode().value();
            var results=executor.invokeAll(List.of(action,action));
            assertThat(List.of(results.get(0).get(),results.get(1).get())).containsExactlyInAnyOrder(200,409);
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM repairs WHERE repair_request_id=?",Integer.class,request)).isEqualTo(1);
    }
    @Test void rollsBackRequestWhenEquipmentUpdateFails() {
        String admin=token("admin"); long equipment=createEquipment(admin);
        jdbc.execute("ALTER TABLE equipments ADD CONSTRAINT test_reject_hong CHECK(status<>'HONG')");
        try {
            assertThat(call(HttpMethod.POST,"/api/v1/repair-requests",Map.of("equipmentId",equipment,"issueDescription","Rollback test"),admin).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
            assertThat(jdbc.queryForObject("SELECT count(*) FROM repair_requests WHERE equipment_id=?",Integer.class,equipment)).isZero();
        } finally { jdbc.execute("ALTER TABLE equipments DROP CONSTRAINT test_reject_hong"); }
    }
    @Test void refreshRotationAndReuseRevokeTheSession() {
        Map original=login("admin");
        var rotated=call(HttpMethod.POST,"/api/v1/auth/refresh",Map.of("refreshToken",original.get("refreshToken")),null);
        assertThat(rotated.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.GET,"/api/v1/auth/me",null,(String)rotated.getBody().get("accessToken")).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.POST,"/api/v1/auth/refresh",Map.of("refreshToken",original.get("refreshToken")),null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(call(HttpMethod.GET,"/api/v1/auth/me",null,(String)rotated.getBody().get("accessToken")).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
    @Test void logoutImmediatelyInvalidatesAccessAndRefresh() {
        Map session=login("admin"); String access=(String)session.get("accessToken");
        assertThat(call(HttpMethod.POST,"/api/v1/auth/logout",null,access).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.GET,"/api/v1/auth/me",null,access).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(call(HttpMethod.POST,"/api/v1/auth/refresh",Map.of("refreshToken",session.get("refreshToken")),null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
    @Test void adminCanCreateAndLockAccountWithoutLeakingHash() {
        String admin=token("admin"); String username="user-"+UUID.randomUUID();
        var created=call(HttpMethod.POST,"/api/v1/users",Map.of("username",username,"displayName","Tài khoản test","email",username+"@example.test","password",PASSWORD,"roles",List.of("DEPARTMENT_STAFF")),admin);
        assertThat(created.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(created.getBody()).doesNotContainKeys("password");
        String access=token(username); long id=((Number)created.getBody().get("id")).longValue();
        assertThat(call(HttpMethod.PATCH,"/api/v1/users/"+id+"/active",Map.of("active",false),admin).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.GET,"/api/v1/auth/me",null,access).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(http.postForEntity("/api/v1/auth/login",Map.of("username",username,"password",PASSWORD),Map.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
    @Test void databaseRejectsRepairLinkedToWrongEquipment() {
        String admin=token("admin"); long request=((Number)report(id("equipments","EQ-DEMO-A"),admin).get("id")).longValue();
        assertThatThrownBy(() -> jdbc.update("INSERT INTO repairs(repair_request_id,equipment_id,start_date) VALUES(?,?,now())",request,id("equipments","EQ-DEMO-B"))).isInstanceOf(DataIntegrityViolationException.class);
    }
    @Test void validatesDepartmentMembershipAssignmentsAndCatalogAccess() {
        String admin=token("admin"),staff=token("staff");
        var department=call(HttpMethod.POST,"/api/v1/departments",Map.of("code","K-"+UUID.randomUUID(),"name","Khoa kiểm thử"),admin);
        assertThat(department.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long dep=((Number)department.getBody().get("id")).longValue(), user=jdbc.queryForObject("SELECT id FROM users WHERE username='staff'",Long.class);
        Map member=Map.of("userId",user,"startedOn",java.time.LocalDate.now().toString());
        assertThat(call(HttpMethod.POST,"/api/v1/departments/"+dep+"/members",member,admin).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.POST,"/api/v1/departments/"+dep+"/members",member,admin).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.GET,"/api/v1/catalogs",null,staff).getStatusCode()).isEqualTo(HttpStatus.OK);
        long equipment=id("equipments","EQ-DEMO-A");
        assertThat(call(HttpMethod.POST,"/api/v1/equipments/"+equipment+"/assignees",Map.of("userId",user,"relationType","NguoiPhuTrachChinh"),admin).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.POST,"/api/v1/equipments/"+equipment+"/assignees",Map.of("userId",user,"relationType","NguoiPhuTrachChinh"),admin).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
    @Test void exposesOpenApiAndHealth() {
        assertThat(http.getForEntity("/actuator/health",Map.class).getStatusCode()).isEqualTo(HttpStatus.OK);
        var api=http.getForEntity("/v3/api-docs",Map.class);
        assertThat(api.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat((Map)api.getBody().get("paths")).containsKeys("/api/v1/equipments","/api/v1/auth/login","/api/v1/repair-requests/{id}/complete");
        assertThat(http.getForEntity("/v3/api-docs.yaml",String.class).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(http.getForEntity("/swagger-ui/index.html",String.class).getStatusCode()).isEqualTo(HttpStatus.OK);
    }
    @Test void searchesLiteralTextAndPreventsQueryInjection() {
        String admin=token("admin");
        Map found=call(HttpMethod.GET,"/api/v1/equipments?q=EQ-DEMO-A",null,admin).getBody();
        assertThat((List)found.get("items")).hasSize(1);
        var headers=new HttpHeaders(); headers.setBearerAuth(admin);
        Map malicious=http.exchange("/api/v1/equipments?q={q}",HttpMethod.GET,new HttpEntity<>(headers),Map.class,"' OR 1=1 --").getBody();
        assertThat((List)malicious.get("items")).isEmpty();
    }
    @Test void servesOnlyExplicitReadOnlyWebAssetsWithoutOpeningPrivateApi() {
        var asset=http.getForEntity("/assets/security-probe.txt",String.class);
        assertThat(asset.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(asset.getBody()).contains("Public UI asset test fixture");
        assertThat(http.getForEntity("/private-probe.txt",String.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(http.getForEntity("/.env.local",String.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(call(HttpMethod.GET,"/api/v1/equipments",null,null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(call(HttpMethod.POST,"/assets/security-probe.txt",Map.of(),null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
    @Test void concurrentRefreshSerializesRotationWithoutDeadlock() throws Exception {
        String refresh=(String)login("admin").get("refreshToken");
        try(var executor=Executors.newFixedThreadPool(2)) {
            Callable<Integer> action=() -> call(HttpMethod.POST,"/api/v1/auth/refresh",Map.of("refreshToken",refresh),null).getStatusCode().value();
            var results=executor.invokeAll(List.of(action,action),15,TimeUnit.SECONDS);
            assertThat(List.of(results.get(0).get(),results.get(1).get())).containsExactlyInAnyOrder(200,401);
        }
    }
}
