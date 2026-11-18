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
        assertThat(jdbc.queryForObject("SELECT count(*) FROM information_schema.tables WHERE table_schema='public' AND table_type='BASE TABLE'",Integer.class)).isEqualTo(34);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM flyway_schema_history WHERE success",Integer.class)).isEqualTo(3);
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
    private Map created(String route,Map body,String token){var r=call(HttpMethod.POST,route,body,token);assertThat(r.getStatusCode()).withFailMessage("%s: %s",route,r.getBody()).isEqualTo(HttpStatus.CREATED);return r.getBody();}
    private long key(Map row){return ((Number)row.get("id")).longValue();}
    private Map decision(Map row){return Map.of("version",row.get("version"),"note","Kiểm thử quyết định");}
    @Test void recordsCareSchedulesExecutionsAndInspectionsWithScopeAndVersions(){
        String admin=token("admin"),tech=token("technician"),staff=token("staff");long eq=createEquipment(admin);String today=java.time.LocalDate.now().toString();
        var warranty=Map.of("equipmentId",eq,"startDate",today,"endDate",today);
        assertThat(call(HttpMethod.POST,"/api/v1/care/warranties",warranty,staff).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        created("/api/v1/care/warranties",warranty,admin);
        assertThat(call(HttpMethod.POST,"/api/v1/care/warranties",Map.of("equipmentId",eq,"startDate",today,"endDate","2020-01-01"),admin).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        Map plan=created("/api/v1/care/maintenances",Map.of("equipmentId",eq,"title","Bảo trì test","startDate",today,"frequencyMonths",6),tech);
        Map log=Map.of("version",0,"performedDate",today,"resultStatus","DAT","notes","Kiểm tra hoạt động");
        created("/api/v1/care/maintenances/"+key(plan)+"/logs",log,tech);
        assertThat(call(HttpMethod.POST,"/api/v1/care/maintenances/"+key(plan)+"/logs",log,tech).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        Map inspection=Map.of("equipmentId",eq,"inspectionDate",today,"nextInspectionDate",today,"inspectionBody","Đơn vị mẫu","certificateNumber","CERT-TEST","result","DAT");
        created("/api/v1/care/inspections",inspection,tech);
        assertThat(call(HttpMethod.GET,"/api/v1/care/inspections?equipmentId="+id("equipments","EQ-DEMO-B"),null,staff).getBody().get("items")).asList().isEmpty();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM maintenance_logs WHERE performed_by_user_id=(SELECT id FROM users WHERE username='technician')",Long.class)).isPositive();
        var due=http.exchange("/api/v1/care/due",HttpMethod.GET,new HttpEntity<>(bearer(tech)),List.class);
        assertThat(due.getStatusCode()).isEqualTo(HttpStatus.OK);assertThat(due.getBody()).isNotEmpty();
    }
    private HttpHeaders bearer(String token){var h=new HttpHeaders();h.setBearerAuth(token);return h;}
    @Test void transfersAtomicallyAndRejectsStaleAndOpenRepairChanges(){
        String admin=token("admin"),staff=token("staff");long eq=createEquipment(admin),b=id("departments","KHOA-B");
        Map input=Map.of("equipmentId",eq,"equipmentVersion",0,"toDepartmentId",b,"transferDate",java.time.LocalDate.now().toString(),"reason","Điều chuyển thử");
        assertThat(call(HttpMethod.POST,"/api/v1/assets/transfers",input,staff).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        Map transfer=created("/api/v1/assets/transfers",input,admin);
        var approved=call(HttpMethod.POST,"/api/v1/assets/transfers/"+key(transfer)+"/approve",decision(transfer),admin);assertThat(approved.getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(jdbc.queryForObject("SELECT department_id FROM equipments WHERE id=?",Long.class,eq)).isEqualTo(b);
        assertThat(call(HttpMethod.GET,"/api/v1/equipments/"+eq,null,staff).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(call(HttpMethod.POST,"/api/v1/assets/transfers/"+key(transfer)+"/approve",decision(transfer),admin).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        long broken=createEquipment(admin);report(broken,staff);
        assertThat(call(HttpMethod.POST,"/api/v1/assets/transfers",Map.of("equipmentId",broken,"equipmentVersion",1,"toDepartmentId",b,"transferDate",java.time.LocalDate.now().toString(),"reason","Không hợp lệ"),admin).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
    @Test void procurementUsesPrincipalAndDepartmentAndLiquidationKeepsHistory(){
        String admin=token("admin"),staff=token("staff"),manager=token("manager");
        Map input=Map.of("departmentId",id("departments","KHOA-A"),"title","Mua thiết bị mẫu","estimatedCost",1000,"requestedByUserId",999999);
        Map request=created("/api/v1/assets/procurements",input,staff);
        assertThat(((Number)request.get("requestedByUserId")).longValue()).isEqualTo(jdbc.queryForObject("SELECT id FROM users WHERE username='staff'",Long.class));
        assertThat(call(HttpMethod.POST,"/api/v1/assets/procurements/"+key(request)+"/approve",decision(request),staff).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST,"/api/v1/assets/procurements/"+key(request)+"/approve",decision(request),manager).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.POST,"/api/v1/assets/procurements",Map.of("departmentId",id("departments","KHOA-B"),"title","Sai khoa","estimatedCost",1000),staff).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        long eq=createEquipment(admin);Map liquidation=created("/api/v1/assets/liquidations",Map.of("equipmentId",eq,"equipmentVersion",0,"liquidationDate",java.time.LocalDate.now().toString(),"reason","Kết thúc sử dụng","recoveredAmount",500),admin);
        assertThat(call(HttpMethod.POST,"/api/v1/assets/liquidations/"+key(liquidation)+"/approve",decision(liquidation),admin).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.GET,"/api/v1/equipments/"+eq,null,admin).getBody().get("status")).isEqualTo("DA_THANH_LY");
        var retired=call(HttpMethod.GET,"/api/v1/equipments/"+eq,null,admin).getBody();assertThat(call(HttpMethod.PUT,"/api/v1/equipments/"+eq,retired,admin).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.POST,"/api/v1/repair-requests",Map.of("equipmentId",eq,"issueDescription","Không thể sửa tài sản đã thanh lý"),admin).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM operation_events WHERE entity_type='liquidations' AND entity_id=?",Integer.class,key(liquidation))).isEqualTo(2);
    }
    @Test void inventoryRequiresEveryItemAndBecomesImmutableOnClose(){
        String admin=token("admin");String code="K-"+UUID.randomUUID();Map dep=created("/api/v1/departments",Map.of("code",code,"name","Khoa kiểm kê"),admin);
        Map eqInput=equipment("INV-"+UUID.randomUUID());eqInput.put("departmentId",key(dep));created("/api/v1/equipments",eqInput,admin);
        Map batch=created("/api/v1/assets/inventories",Map.of("departmentId",key(dep),"title","Đợt kiểm kê riêng","startDate",java.time.LocalDate.now().toString()),admin);long id=key(batch);
        assertThat(call(HttpMethod.POST,"/api/v1/assets/inventories/"+id+"/close",decision(batch),admin).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        Map item=(Map)((List)call(HttpMethod.GET,"/api/v1/assets/inventories/"+id+"/items",null,admin).getBody().get("items")).getFirst();
        Map result=Map.of("version",0,"present",true,"actualDepartmentId",key(dep),"actualStatus","DANG_SU_DUNG","notes","Đã đối chiếu");String route="/api/v1/assets/inventories/"+id+"/items/"+key(item);
        assertThat(call(HttpMethod.PUT,route,result,admin).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.PUT,route,result,admin).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        Map current=call(HttpMethod.GET,"/api/v1/assets/inventories/"+id,null,admin).getBody();assertThat(call(HttpMethod.POST,"/api/v1/assets/inventories/"+id+"/close",decision(current),admin).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.PUT,route,Map.of("version",1,"present",false,"notes","Đã đóng"),admin).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
    @Test void stockRetriesAreIdempotentAndConcurrentAllocationsCannotOverdraw() throws Exception{
        String admin=token("admin"),staff=token("staff");Map category=created("/api/v1/administration/catalogs/supply-categories",Map.of("code","VT-"+UUID.randomUUID(),"name","Vật tư test"),admin);long id=key(category);
        Map receipt=Map.of("supplyCategoryId",id,"quantity",10,"reference","Nhập thử","requestKey",UUID.randomUUID().toString());
        created("/api/v1/stock/receipt",receipt,admin);created("/api/v1/stock/receipt",receipt,admin);
        assertThat(jdbc.queryForObject("SELECT quantity_in_stock FROM supplies_inventory WHERE supply_category_id=?",Integer.class,id)).isEqualTo(10);
        assertThat(call(HttpMethod.POST,"/api/v1/stock/receipt",receipt,staff).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        try(var executor=Executors.newFixedThreadPool(2)){
            Callable<Integer> allocate=()->call(HttpMethod.POST,"/api/v1/stock/allocate",Map.of("supplyCategoryId",id,"quantity",7,"departmentId",id("departments","KHOA-A"),"reference","Cấp thử","requestKey",UUID.randomUUID().toString()),admin).getStatusCode().value();
            var rs=executor.invokeAll(List.of(allocate,allocate),15,TimeUnit.SECONDS);assertThat(List.of(rs.get(0).get(),rs.get(1).get())).containsExactlyInAnyOrder(201,409);
        }
        assertThat(jdbc.queryForObject("SELECT quantity_in_stock FROM supplies_inventory WHERE supply_category_id=?",Integer.class,id)).isEqualTo(3);
        assertThat(jdbc.queryForObject("SELECT sum(CASE WHEN kind='ALLOCATION' THEN -quantity ELSE quantity END) FROM stock_movements WHERE supply_category_id=?",Integer.class,id)).isEqualTo(3);
    }
    @Test void catalogsProtectVersionsAndDepartmentHierarchyCannotCycle(){
        String admin=token("admin"),staff=token("staff");Map c=created("/api/v1/administration/catalogs/categories",Map.of("code","CAT-"+UUID.randomUUID(),"name","Nhóm mới"),admin);
        var update=new HashMap(c);update.put("name","Tên đã sửa");assertThat(call(HttpMethod.PUT,"/api/v1/administration/catalogs/categories/"+key(c),update,admin).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.PUT,"/api/v1/administration/catalogs/categories/"+key(c),update,admin).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.POST,"/api/v1/administration/catalogs/categories",Map.of("code","X","name","Không được"),staff).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST,"/api/v1/administration/catalogs/users",Map.of("name","Injection"),admin).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        Map dep=created("/api/v1/departments",Map.of("code","D-"+UUID.randomUUID(),"name","Không vòng lặp"),admin);var cyclic=new HashMap(dep);cyclic.put("parentDepartmentId",key(dep));assertThat(call(HttpMethod.PUT,"/api/v1/departments/"+key(dep),cyclic,admin).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
    @Test void sessionsArePrivateAndRevocationImmediatelyInvalidatesAccess(){
        Map a=login("admin"),other=login("staff");String admin=(String)a.get("accessToken"),staff=(String)other.get("accessToken");
        var sessions=http.exchange("/api/v1/administration/sessions",HttpMethod.GET,new HttpEntity<>(bearer(admin)),List.class);Map current=(Map)sessions.getBody().getFirst();
        assertThat(current).doesNotContainKeys("tokenHash","password","refreshToken");long session=key(current);
        assertThat(call(HttpMethod.DELETE,"/api/v1/administration/sessions/"+session,null,staff).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(call(HttpMethod.DELETE,"/api/v1/administration/sessions/"+session,null,admin).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.GET,"/api/v1/equipments",null,admin).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
    @Test void roleChangesRequireAdminAndPreserveTheLastAdministrator(){
        String admin=token("admin"),manager=token("manager");long staffId=jdbc.queryForObject("SELECT id FROM users WHERE username='staff'",Long.class);
        long staffRole=jdbc.queryForObject("SELECT id FROM roles WHERE name='DEPARTMENT_STAFF'",Long.class);
        assertThat(call(HttpMethod.PUT,"/api/v1/administration/accounts/"+staffId+"/roles",Map.of("roleIds",List.of(staffRole)),manager).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        long adminId=jdbc.queryForObject("SELECT id FROM users WHERE username='admin'",Long.class);
        assertThat(call(HttpMethod.PUT,"/api/v1/administration/accounts/"+adminId+"/roles",Map.of("roleIds",List.of(staffRole)),admin).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        long read=jdbc.queryForObject("SELECT id FROM permissions WHERE name='EQUIPMENT_READ'",Long.class);
        Map custom=created("/api/v1/administration/roles",Map.of("name","TEST_"+UUID.randomUUID().toString().replace("-", "").toUpperCase(),"permissionIds",List.of(read)),admin);
        assertThat(call(HttpMethod.PUT,"/api/v1/administration/roles/"+key(custom),Map.of("name",custom.get("name"),"permissionIds",List.of(read),"version",99),admin).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }
    @Test void passwordChangeChecksOldPasswordAndRevokesOtherDevicesOnly(){
        String admin=token("admin"),username="pw-"+UUID.randomUUID();created("/api/v1/users",Map.of("username",username,"displayName","Tài khoản mật khẩu","email",username+"@example.test","password",PASSWORD,"roles",List.of("DEPARTMENT_STAFF")),admin);
        String first=token(username),second=token(username),newPassword=" Test-Only-New-Strong-Password ";
        assertThat(call(HttpMethod.PUT,"/api/v1/administration/password",Map.of("currentPassword","wrong","newPassword",newPassword),first).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(call(HttpMethod.PUT,"/api/v1/administration/password",Map.of("currentPassword",PASSWORD,"newPassword",newPassword),first).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.GET,"/api/v1/auth/me",null,second).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(call(HttpMethod.GET,"/api/v1/auth/me",null,first).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(http.postForEntity("/api/v1/auth/login",Map.of("username",username,"password",newPassword),Map.class).getStatusCode()).isEqualTo(HttpStatus.OK);
    }
    @Test void adminPasswordResetRevokesAllSessionsAndPreservesRolesAndAccountStatus(){
        String admin=token("admin"),username="reset-"+UUID.randomUUID();
        Map account=created("/api/v1/users",Map.of("username",username,"displayName","Password reset test","email",username+"@example.test","password",PASSWORD,"roles",List.of("DEPARTMENT_STAFF")),admin);
        Map first=login(username),second=login(username);
        String route="/api/v1/administration/accounts/"+key(account)+"/password";
        String next="New-Password-For-Reset-2026";
        assertThat(call(HttpMethod.PUT,route,Map.of("newPassword",next),admin).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        for(Map session:List.of(first,second)){
            assertThat(call(HttpMethod.GET,"/api/v1/auth/me",null,(String)session.get("accessToken")).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
            assertThat(http.postForEntity("/api/v1/auth/refresh",Map.of("refreshToken",session.get("refreshToken")),Map.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        }
        assertThat(http.postForEntity("/api/v1/auth/login",Map.of("username",username,"password",PASSWORD),Map.class).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        Map signedIn=http.postForEntity("/api/v1/auth/login",Map.of("username",username,"password",next),Map.class).getBody();
        assertThat((Map)signedIn.get("user")).containsEntry("username",username);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM user_roles WHERE user_id=?",Integer.class,key(account))).isEqualTo(1);
        assertThat(call(HttpMethod.PATCH,"/api/v1/users/"+key(account)+"/active",Map.of("active",false),admin).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.PUT,route,Map.of("newPassword",PASSWORD),admin).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(jdbc.queryForObject("SELECT is_active FROM users WHERE id=?",Boolean.class,key(account))).isFalse();
    }
    @Test void passwordResetRequiresAdminAndRejectsInvalidPasswordsWithoutRevokingSessions(){
        String admin=token("admin"),username="reset-access-"+UUID.randomUUID();
        Map account=created("/api/v1/users",Map.of("username",username,"displayName","Reset permissions test","email",username+"@example.test","password",PASSWORD,"roles",List.of("DEPARTMENT_STAFF")),admin);
        String user=token(username),route="/api/v1/administration/accounts/"+key(account)+"/password";
        assertThat(call(HttpMethod.PUT,route,Map.of("newPassword",PASSWORD),null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
        assertThat(call(HttpMethod.PUT,route,Map.of("newPassword",PASSWORD),user).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        long permission=jdbc.queryForObject("SELECT id FROM permissions WHERE name='USER_MANAGE'",Long.class);
        Map role=created("/api/v1/administration/roles",Map.of("name","RESET_"+UUID.randomUUID().toString().replace("-","").toUpperCase(),"permissionIds",List.of(permission)),admin);
        assertThat(call(HttpMethod.PUT,"/api/v1/administration/accounts/"+key(account)+"/roles",Map.of("roleIds",List.of(key(role))),admin).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.PUT,route,Map.of("newPassword",PASSWORD),user).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        for(Map<String,Object> invalid:List.<Map<String,Object>>of(Map.of(),Map.of("newPassword","short"),Map.of("newPassword","ấ".repeat(30)))){
            assertThat(call(HttpMethod.PUT,route,invalid,admin).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        }
        assertThat(call(HttpMethod.PUT,"/api/v1/administration/accounts/999999999/password",Map.of("newPassword",PASSWORD),admin).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(call(HttpMethod.GET,"/api/v1/auth/me",null,user).getStatusCode()).isEqualTo(HttpStatus.OK);
    }
    @Test void upgradesVersionTwoSchemaWithoutLosingExistingUsersAndRoleGrants() throws Exception{
        String url=POSTGRES.getJdbcUrl("postgres","postgres");
        org.flywaydb.core.Flyway.configure().dataSource(url,"postgres","").schemas("upgrade_probe").defaultSchema("upgrade_probe").target("2").load().migrate();
        try(var connection=java.sql.DriverManager.getConnection(url,"postgres","");var statement=connection.createStatement()){
            statement.execute("SET search_path=upgrade_probe");statement.execute("INSERT INTO users(display_name,username,email,password) VALUES('Dữ liệu cũ','existing','existing@example.test','test-only-unused-hash')");statement.execute("INSERT INTO roles(name) VALUES('ADMIN')");statement.execute("INSERT INTO supply_categories(code,name) VALUES('OLD','Vật tư cũ')");statement.execute("INSERT INTO supplies_inventory(supply_category_id,quantity_in_stock) SELECT id,5 FROM supply_categories WHERE code='OLD'");
        }
        org.flywaydb.core.Flyway.configure().dataSource(url,"postgres","").schemas("upgrade_probe").defaultSchema("upgrade_probe").load().migrate();
        assertThat(jdbc.queryForObject("SELECT username FROM upgrade_probe.users",String.class)).isEqualTo("existing");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM upgrade_probe.role_permissions",Integer.class)).isEqualTo(5);
        assertThat(jdbc.queryForObject("SELECT balance_after FROM upgrade_probe.stock_movements WHERE kind='OPENING'",Integer.class)).isEqualTo(5);
    }
    @Test void providerGroupsAndProjectReferencesSurviveEquipmentReads(){
        String admin=token("admin");String suffix=UUID.randomUUID().toString();Map category=created("/api/v1/administration/catalogs/categories",Map.of("code","C-"+suffix,"name","Nhóm đối chiếu"),admin);
        Map provider=created("/api/v1/administration/catalogs/providers",Map.of("code","P-"+suffix,"name","Nhà cung cấp thử","email","vendor@example.test"),admin);
        assertThat(call(HttpMethod.PUT,"/api/v1/administration/catalogs/providers/"+key(provider)+"/categories",Map.of("version",0,"categoryIds",List.of(key(category))),admin).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        var linked=http.exchange("/api/v1/administration/catalogs/providers/"+key(provider)+"/categories",HttpMethod.GET,new HttpEntity<>(bearer(admin)),List.class);assertThat(linked.getBody()).hasSize(1);
        assertThat(call(HttpMethod.PUT,"/api/v1/administration/catalogs/providers/"+key(provider)+"/categories",Map.of("version",1,"categoryIds",List.of(999999999)),admin).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        Map project=created("/api/v1/administration/catalogs/projects",Map.of("code","PR-"+suffix,"name","Gói thầu thử","startDate","2026-01-01","endDate","2026-12-31"),admin);
        Map unit=created("/api/v1/administration/catalogs/units",Map.of("name","Bộ thử "+suffix),admin);
        Map type=created("/api/v1/administration/catalogs/device-types",Map.of("code","DV-"+suffix,"name","Chủng loại thử","categoryId",key(category)),admin);
        Map input=equipment("FULL-"+suffix);input.putAll(Map.of("projectId",key(project),"providerId",key(provider),"unitId",key(unit),"deviceId",key(type)));
        Map eq=created("/api/v1/equipments",input,admin);assertThat(eq.get("projectId")).isEqualTo((int)key(project));
    }
    @Test void rolePermissionChangesApplyToExistingSessions(){
        String admin=token("admin"),name="r-"+UUID.randomUUID();Map account=created("/api/v1/users",Map.of("username",name,"displayName","Đổi quyền","email",name+"@example.test","password",PASSWORD,"roles",List.of("DEPARTMENT_STAFF")),admin);String session=token(name);
        long read=jdbc.queryForObject("SELECT id FROM permissions WHERE name='EQUIPMENT_READ'",Long.class),request=jdbc.queryForObject("SELECT id FROM permissions WHERE name='REPAIR_REQUEST'",Long.class);
        Map role=created("/api/v1/administration/roles",Map.of("name","ROLE_"+UUID.randomUUID().toString().replace("-","").toUpperCase(),"permissionIds",List.of(read)),admin);
        assertThat(call(HttpMethod.PUT,"/api/v1/administration/accounts/"+key(account)+"/roles",Map.of("roleIds",List.of(key(role))),admin).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat((List)call(HttpMethod.GET,"/api/v1/auth/me",null,session).getBody().get("permissions")).doesNotContain("REPAIR_REQUEST");
        assertThat(call(HttpMethod.PUT,"/api/v1/administration/roles/"+key(role),Map.of("name",role.get("name"),"permissionIds",List.of(read,request),"version",0),admin).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat((List)call(HttpMethod.GET,"/api/v1/auth/me",null,session).getBody().get("permissions")).contains("REPAIR_REQUEST");
    }
    @Test void endingMembershipRemovesScopeWithoutDeletingEmploymentHistory(){
        String admin=token("admin"),name="dept-"+UUID.randomUUID();Map account=created("/api/v1/users",Map.of("username",name,"displayName","Nhân sự thử","email",name+"@example.test","password",PASSWORD,"roles",List.of("DEPARTMENT_STAFF")),admin);
        long dep=id("departments","KHOA-A"),eq=id("equipments","EQ-DEMO-A");String start=java.time.LocalDate.now().minusDays(3).toString();assertThat(call(HttpMethod.POST,"/api/v1/departments/"+dep+"/members",Map.of("userId",key(account),"startedOn",start),admin).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        String staff=token(name);assertThat(call(HttpMethod.GET,"/api/v1/equipments/"+eq,null,staff).getStatusCode()).isEqualTo(HttpStatus.OK);
        long member=jdbc.queryForObject("SELECT id FROM department_users WHERE department_id=? AND user_id=?",Long.class,dep,key(account));String route="/api/v1/departments/"+dep+"/members/"+member+"/end";
        assertThat(call(HttpMethod.PUT,route,Map.of("endedOn",java.time.LocalDate.now().minusDays(5).toString()),admin).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(call(HttpMethod.PUT,route,Map.of("endedOn",java.time.LocalDate.now().minusDays(1).toString()),admin).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.GET,"/api/v1/equipments/"+eq,null,staff).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM department_users WHERE id=?",Integer.class,member)).isEqualTo(1);
    }
    @Test void stockRejectsChangedIdempotencyPayloadAndInvalidTargetsWithoutChangingBalance(){
        String admin=token("admin");Map category=created("/api/v1/administration/catalogs/supply-categories",Map.of("code","VT-"+UUID.randomUUID(),"name","Vật tư ngoại lệ"),admin);long id=key(category);String requestKey=UUID.randomUUID().toString();
        created("/api/v1/stock/receipt",Map.of("supplyCategoryId",id,"quantity",10,"reference","Chứng từ","requestKey",requestKey),admin);
        assertThat(call(HttpMethod.POST,"/api/v1/stock/receipt",Map.of("supplyCategoryId",id,"quantity",11,"reference","Chứng từ","requestKey",requestKey),admin).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.POST,"/api/v1/stock/receipt",Map.of("supplyCategoryId",id,"quantity",-1,"reference","Sai","requestKey",UUID.randomUUID().toString()),admin).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(call(HttpMethod.POST,"/api/v1/stock/allocate",Map.of("supplyCategoryId",id,"quantity",1,"departmentId",id("departments","KHOA-A"),"equipmentId",id("equipments","EQ-DEMO-A"),"reference","Hai đích","requestKey",UUID.randomUUID().toString()),admin).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(jdbc.queryForObject("SELECT quantity_in_stock FROM supplies_inventory WHERE supply_category_id=?",Integer.class,id)).isEqualTo(10);
    }
    @Test void allowsExplicitLocalGatewayOriginWithoutOpeningCorsToOtherSites(){
        var headers=new HttpHeaders();headers.setOrigin("http://127.0.0.1:8081");headers.setAccessControlRequestMethod(HttpMethod.POST);headers.setAccessControlRequestHeaders(List.of("Authorization","Content-Type"));
        var allowed=http.exchange("/api/v1/equipments",HttpMethod.OPTIONS,new HttpEntity<>(headers),String.class);assertThat(allowed.getStatusCode()).isEqualTo(HttpStatus.OK);assertThat(allowed.getHeaders().getAccessControlAllowOrigin()).isEqualTo("http://127.0.0.1:8081");assertThat(allowed.getHeaders().getAccessControlAllowCredentials()).isFalse();
        headers.setOrigin("https://evil.example");assertThat(http.exchange("/api/v1/equipments",HttpMethod.OPTIONS,new HttpEntity<>(headers),String.class).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
}
