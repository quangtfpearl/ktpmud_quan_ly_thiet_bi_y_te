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
    @Autowired vn.edu.qltbyt.config.DemoData demo;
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
    @Test @org.springframework.transaction.annotation.Transactional
    void onlineHospitalSamplePreservesExistingRecordsAndCanBeRetried() {
        var importer=new vn.edu.qltbyt.config.OnlineHospitalDemo(jdbc.getDataSource(),jdbc,demo);
        jdbc.update("UPDATE users SET username='old-'||username,email='old-'||email WHERE username IN ('director','manager2')");
        int oldAssets=jdbc.queryForObject("SELECT count(*) FROM equipments",Integer.class);
        int oldWards=jdbc.queryForObject("SELECT count(*) FROM departments",Integer.class);
        int oldMemberships=jdbc.queryForObject("SELECT count(*) FROM department_users",Integer.class);
        int oldTickets=jdbc.queryForObject("SELECT count(*) FROM procurement_requests",Integer.class);
        int oldUsers=jdbc.queryForObject("SELECT count(*) FROM users",Integer.class);
        jdbc.update("UPDATE equipments SET status='HONG' WHERE code='EQ-DEMO-A'");
        importer.run(null);
        importer.run(null);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM equipments",Integer.class)).isEqualTo(oldAssets+69);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM departments",Integer.class)).isEqualTo(oldWards+6);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM procurement_requests",Integer.class)).isEqualTo(oldTickets);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM department_users",Integer.class)).isEqualTo(oldMemberships+1);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM users",Integer.class)).isEqualTo(oldUsers+2);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM repairs WHERE repair_details LIKE '[Mẫu 90N-261215]%'",Integer.class)).isEqualTo(25);
        assertThat(jdbc.queryForObject("SELECT sum(repair_cost) FROM repairs WHERE repair_details LIKE '[Mẫu 90N-261215]%'",Long.class)).isEqualTo(89240000L);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM equipment_usage l JOIN equipments e ON e.id=l.equipment_id WHERE e.code LIKE 'BV26-%'",Integer.class)).isEqualTo(4806);
        assertThat(jdbc.queryForObject("SELECT count(DISTINCT cost_department_id) FROM repairs WHERE repair_details LIKE '[Mẫu 90N-261215]%'",Integer.class)).isEqualTo(6);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM users u JOIN user_roles ur ON ur.user_id=u.id JOIN roles r ON r.id=ur.role_id WHERE (u.username='director' AND r.name='DIRECTOR') OR (u.username='manager2' AND r.name='EQUIPMENT_MANAGER')",Integer.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM repair_requests r JOIN equipments e ON e.id=r.equipment_id WHERE e.code='EQ-DEMO-A'",Integer.class)).isZero();
        assertThat(jdbc.queryForObject("SELECT count(*) FROM repair_requests r JOIN equipments e ON e.id=r.equipment_id WHERE e.code LIKE 'BV26-%'",Integer.class)).isEqualTo(9);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM stock_movement_lots ml JOIN stock_lots l ON l.id=ml.lot_id JOIN supply_categories c ON c.id=l.supply_category_id WHERE c.code LIKE 'BV26-%'",Integer.class)).isEqualTo(3);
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
        return existingEquipment(equipment("TEST-"+UUID.randomUUID()));
    }
    // Seed an already deployed device from before commissioning was introduced.
    private long existingEquipment(Map input) {
        return jdbc.queryForObject("INSERT INTO equipments(code,title,department_id,device_id,status) VALUES(?,?,?,?,'DANG_SU_DUNG') RETURNING id",
            Long.class,input.get("code"),input.get("title"),input.get("departmentId"),input.get("deviceId"));
    }
    private Map report(long equipment,String token) {
        var response=call(HttpMethod.POST,"/api/v1/repair-requests",Map.of("equipmentId",equipment,"issueDescription","Màn hình không lên","priority","CAO"),token);
        assertThat(response.getStatusCode()).isEqualTo(HttpStatus.CREATED); return response.getBody();
    }
    @Test void migratesAllSourceTablesOnRealPostgres() {
        assertThat(jdbc.queryForObject("SELECT version()",String.class)).contains("PostgreSQL");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM information_schema.tables WHERE table_schema='public' AND table_type='BASE TABLE'",Integer.class)).isEqualTo(41);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM flyway_schema_history WHERE success",Integer.class)).isEqualTo(12);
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
    @Test void equipmentStatusChartCountsCurrentAssetsAndRespectsDepartmentScope() {
        String route="/api/v1/equipments/status-by-department";
        String operator=token("manager2");
        String code="CHART-"+UUID.randomUUID();
        int department=jdbc.queryForObject("INSERT INTO departments(code,name) VALUES(?,?) RETURNING id",Integer.class,code,code);
        for(String status:List.of("DANG_SU_DUNG","HONG","BAO_TRI","CHUA_SU_DUNG","DA_THANH_LY")) {
            var input=equipment(code.substring(0,20)+status);
            input.put("departmentId",department);
            long eq=existingEquipment(input);
            jdbc.update("UPDATE equipments SET status=? WHERE id=?",status,eq);
        }
        List<Map> rows=(List<Map>)call(HttpMethod.GET,route,null,token("manager")).getBody().get("rows");
        assertThat(rows).filteredOn(r->r.get("departmentId").equals(department)).singleElement().satisfies(r->
            assertThat(r).containsEntry("inUse",1).containsEntry("unused",1).containsEntry("broken",1).containsEntry("maintenance",1));
        jdbc.update("UPDATE equipments SET status='DA_THANH_LY' WHERE department_id=?",department);
        rows=(List<Map>)call(HttpMethod.GET,route,null,operator).getBody().get("rows");
        assertThat(rows).filteredOn(r->r.get("departmentId").equals(department)).singleElement().satisfies(r->
            assertThat(r).containsEntry("inUse",0).containsEntry("broken",0).containsEntry("maintenance",0).containsEntry("unused",0));
        List<Map> staffRows=(List<Map>)call(HttpMethod.GET,route,null,token("staff")).getBody().get("rows");
        assertThat(staffRows).isNotEmpty().allSatisfy(r->assertThat(((Number)r.get("departmentId")).longValue()).isEqualTo(id("departments","KHOA-A")));
        assertThat(call(HttpMethod.GET,route,null,null).getStatusCode()).isEqualTo(HttpStatus.UNAUTHORIZED);
    }
    @Test void createsPersistsAndValidatesEquipment() {
        String operator=token("manager2"); var input=equipment("TEST-"+UUID.randomUUID());
        assertThat(call(HttpMethod.POST,"/api/v1/equipments",input,operator).getStatusCode()).isEqualTo(HttpStatus.CREATED);
        assertThat(jdbc.queryForObject("SELECT title FROM equipments WHERE code=?",String.class,input.get("code"))).isEqualTo(input.get("title"));
        assertThat(call(HttpMethod.POST,"/api/v1/equipments",input,operator).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        input.put("code","BAD-"+UUID.randomUUID()); input.put("importPrice",-1);
        assertThat(call(HttpMethod.POST,"/api/v1/equipments",input,operator).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        input.remove("importPrice"); input.put("deviceId",2147483647);
        assertThat(call(HttpMethod.POST,"/api/v1/equipments",input,operator).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(call(HttpMethod.GET,"/api/v1/equipments?size=0",null,operator).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
    @Test void rejectsStaleEquipmentUpdatesAndDirectDepartmentChange() {
        String operator=token("manager2"); long equipment=createEquipment(operator);
        Map current=call(HttpMethod.GET,"/api/v1/equipments/"+equipment,null,operator).getBody();
        var input=equipment((String)current.get("code")); input.put("version",0);
        assertThat(call(HttpMethod.PUT,"/api/v1/equipments/"+equipment,input,operator).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.PUT,"/api/v1/equipments/"+equipment,input,operator).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        input.put("version",1); input.put("departmentId",id("departments","KHOA-B"));
        assertThat(call(HttpMethod.PUT,"/api/v1/equipments/"+equipment,input,operator).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
    @Test void completesRepairWorkflowWithCorrectActorStateAndHistory() {
        String operator=token("manager2"), staff=token("staff"), tech=token("technician"); long equipment=createEquipment(operator);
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
        String base="/api/v1/repair-requests/"+request;
        assertThat(jdbc.queryForObject("SELECT status FROM equipments WHERE id=?",String.class,equipment)).isEqualTo("BAO_TRI");
        var review=Map.of("version",2,"result","DAT","note","Đã đối chiếu kết quả chạy thử");
        assertThat(call(HttpMethod.POST,base+"/review",review,staff).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST,base+"/receive",Map.of("version",2),staff).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        String manager=token("manager");
        assertThat(call(HttpMethod.POST,base+"/review",review,manager).getBody()).containsEntry("status","CHO_BAN_GIAO");
        assertThat(call(HttpMethod.POST,base+"/review",review,manager).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.POST,base+"/receive",Map.of("version",3),operator).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST,base+"/receive",Map.of("version",2),staff).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.POST,base+"/receive",Map.of("version",3),staff).getBody()).containsEntry("status","DA_XU_LY");
        assertThat(jdbc.queryForObject("SELECT status FROM equipments WHERE id=?",String.class,equipment)).isEqualTo("DANG_SU_DUNG");
        Map history=call(HttpMethod.GET,"/api/v1/equipments/"+equipment+"/history",null,staff).getBody();
        assertThat((List)history.get("repairs")).hasSize(1);
    }
    @Test void failedOneOffMaintenanceRequiresFreshPassingEvidenceAndSurvivesShiftChange() {
        String operator=token("manager2"), tech=token("technician"), staff=token("staff");
        long eq=createEquipment(operator);
        String date=vn.edu.qltbyt.common.VietnamDate.today().toString();
        long plan=key(created("/api/v1/care/maintenances",Map.of("equipmentId",eq,"title","Kiểm tra nguồn","startDate",date),tech));
        String logs="/api/v1/care/maintenances/"+plan+"/logs";
        created(logs,Map.of("version",0,"performedDate",date,"resultStatus","KHONG_DAT","notes","Nguồn không ổn định"),tech);
        String list="/api/v1/care/corrective-actions?equipmentId="+eq;
        List<Map> tasks=(List<Map>)call(HttpMethod.GET,list,null,staff).getBody().get("items");
        assertThat(tasks).singleElement().satisfies(t->assertThat(t).containsEntry("reason","Nguồn không ổn định"));
        String task="/api/v1/care/corrective-actions/"+key(tasks.get(0));
        assertThat(call(HttpMethod.POST,task+"/claim",Map.of("version",0,"dueDate",date),staff).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST,task+"/claim",Map.of("version",0,"dueDate",date),tech).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        var close=Map.of("version",1,"resolutionNote","Đã thay nguồn và kiểm tra lại");
        assertThat(call(HttpMethod.POST,task+"/resolve",close,tech).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        Map proof=created(logs,Map.of("version",1,"performedDate",date,"resultStatus","DAT","notes","Đạt khi kiểm tra lại"),tech);
        assertThat(call(HttpMethod.POST,task+"/resolve",close,tech).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        tasks=(List<Map>)call(HttpMethod.GET,list,null,staff).getBody().get("items");
        assertThat(tasks.get(0)).containsEntry("verifiedLogId",proof.get("id")).containsEntry("status","HOAN_THANH");
    }
    @Test void failedInspectionPreventsHandoverUntilVerifiedForTheSameDevice() {
        String operator=token("manager2"),tech=token("technician"),staff=token("staff");
        long eq=createEquipment(operator);
        String base="/api/v1/repair-requests/"+key(report(eq,staff));
        call(HttpMethod.POST,base+"/accept",null,tech);
        call(HttpMethod.POST,base+"/complete",Map.of("version",1,"repairCost",1,"repairDetails","Đã sửa","resultStatus","PHUC_HOI"),tech);
        call(HttpMethod.POST,base+"/review",Map.of("version",2,"result","DAT","note","Đã chạy thử"),operator);
        String date=vn.edu.qltbyt.common.VietnamDate.today().toString();
        var inspection=new HashMap<String,Object>(Map.of("equipmentId",eq,"inspectionDate",date,"nextInspectionDate",date,"inspectionBody","Đơn vị thử","certificateNumber","KD-1","result","KHONG_DAT"));
        created("/api/v1/care/inspections",inspection,tech);
        assertThat(call(HttpMethod.POST,base+"/receive",Map.of("version",3),staff).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        String task="/api/v1/care/corrective-actions/"+jdbc.queryForObject("SELECT id FROM corrective_actions WHERE equipment_id=?",Long.class,eq);
        assertThat(call(HttpMethod.POST,task+"/claim",Map.of("version",0,"dueDate",date),tech).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        inspection.put("result","DAT"); inspection.put("equipmentId",createEquipment(operator));
        created("/api/v1/care/inspections",inspection,tech);
        var close=Map.of("version",1,"resolutionNote","Kiểm định lại theo chứng nhận");
        assertThat(call(HttpMethod.POST,task+"/resolve",close,tech).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        inspection.put("equipmentId",eq);inspection.put("certificateNumber","KD-2");
        created("/api/v1/care/inspections",inspection,tech);
        assertThat(call(HttpMethod.POST,task+"/resolve",close,tech).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.POST,base+"/receive",Map.of("version",3),staff).getBody()).containsEntry("status","DA_XU_LY");
    }
    @Test void unsuccessfulRepairDoesNotMarkEquipmentAsWorking() {
        String operator=token("manager2"),tech=token("technician"); long equipment=createEquipment(operator);
        long request=((Number)report(equipment,operator).get("id")).longValue();
        call(HttpMethod.POST,"/api/v1/repair-requests/"+request+"/accept",null,tech);
        assertThat(call(HttpMethod.POST,"/api/v1/repair-requests/"+request+"/complete",Map.of("version",1,"repairCost",0,"repairDetails","Cần thay linh kiện","resultStatus","CHUA_PHUC_HOI"),tech).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(jdbc.queryForObject("SELECT status FROM equipments WHERE id=?",String.class,equipment)).isEqualTo("HONG");
        assertThat(call(HttpMethod.GET,"/api/v1/repair-requests/"+request,null,tech).getBody()).containsEntry("status","CHO_TIEP_TUC");
    }
    @Test void rejectedReviewKeepsTheEvidenceAndReturnsToTheRepairQueue() {
        String technician=token("technician"),manager=token("manager");
        long equipment=createEquipment(technician);
        long request=((Number)report(equipment,technician).get("id")).longValue();
        String base="/api/v1/repair-requests/"+request;
        call(HttpMethod.POST,base+"/accept",null,technician);
        call(HttpMethod.POST,base+"/complete",Map.of("version",1,"repairCost",10,"repairDetails","Thay dây","resultStatus","PHUC_HOI"),technician);
        var review=Map.of("version",2,"result","KHONG_DAT","note","Màn hình vẫn tắt khi chạy thử");
        assertThat(call(HttpMethod.POST,base+"/review",review,technician).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST,base+"/review",review,manager).getBody()).containsEntry("status","CHO_XU_LY");
        assertThat(call(HttpMethod.POST,base+"/accept",null,technician).getBody()).containsEntry("status","DANG_SUA");
        assertThat(call(HttpMethod.POST,base+"/complete",Map.of("version",4,"repairCost",20,"repairDetails","Thay nguồn","resultStatus","PHUC_HOI"),technician).getBody()).containsEntry("status","CHO_NGHIEM_THU");
        Map history=call(HttpMethod.GET,"/api/v1/equipments/"+equipment+"/history",null,manager).getBody();
        List<Map> attempts=(List<Map>)history.get("repairs");
        assertThat(attempts).hasSize(2);
        assertThat(attempts.get(1)).containsEntry("reviewResult","KHONG_DAT").containsEntry("reviewNote",review.get("note"));
    }
    @Test void acceptsOnlyOnceUnderConcurrentRequests() throws Exception {
        String operator=token("manager2"),tech=token("technician"); long request=((Number)report(createEquipment(operator),operator).get("id")).longValue();
        try(var executor=Executors.newFixedThreadPool(2)) {
            Callable<Integer> action=() -> call(HttpMethod.POST,"/api/v1/repair-requests/"+request+"/accept",null,tech).getStatusCode().value();
            var results=executor.invokeAll(List.of(action,action));
            assertThat(List.of(results.get(0).get(),results.get(1).get())).containsExactlyInAnyOrder(200,409);
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM repairs WHERE repair_request_id=?",Integer.class,request)).isEqualTo(1);
    }
    @Test void rollsBackRequestWhenEquipmentUpdateFails() {
        String operator=token("manager2"); long equipment=createEquipment(operator);
        jdbc.execute("ALTER TABLE equipments ADD CONSTRAINT test_reject_hong CHECK(status<>'HONG')");
        try {
            assertThat(call(HttpMethod.POST,"/api/v1/repair-requests",Map.of("equipmentId",equipment,"issueDescription","Rollback test"),operator).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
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
        String operator=token("manager2"); long request=((Number)report(id("equipments","EQ-DEMO-A"),operator).get("id")).longValue();
        assertThatThrownBy(() -> jdbc.update("INSERT INTO repairs(repair_request_id,equipment_id,start_date) VALUES(?,?,now())",request,id("equipments","EQ-DEMO-B"))).isInstanceOf(DataIntegrityViolationException.class);
    }
    @Test void validatesDepartmentMembershipAssignmentsAndCatalogAccess() {
        String operator=token("manager2"),staff=token("staff");
        var department=call(HttpMethod.POST,"/api/v1/departments",Map.of("code","K-"+UUID.randomUUID(),"name","Khoa kiểm thử"),operator);
        assertThat(department.getStatusCode()).isEqualTo(HttpStatus.CREATED);
        long dep=((Number)department.getBody().get("id")).longValue(), user=jdbc.queryForObject("SELECT id FROM users WHERE username='staff'",Long.class);
        Map member=Map.of("userId",user,"startedOn",java.time.LocalDate.now().toString());
        assertThat(call(HttpMethod.POST,"/api/v1/departments/"+dep+"/members",member,operator).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.POST,"/api/v1/departments/"+dep+"/members",member,operator).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.GET,"/api/v1/catalogs",null,staff).getStatusCode()).isEqualTo(HttpStatus.OK);
        long equipment=id("equipments","EQ-DEMO-A");
        assertThat(call(HttpMethod.POST,"/api/v1/equipments/"+equipment+"/assignees",Map.of("userId",user,"relationType","NguoiPhuTrachChinh"),operator).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.POST,"/api/v1/equipments/"+equipment+"/assignees",Map.of("userId",user,"relationType","NguoiPhuTrachChinh"),operator).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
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
        String operator=token("manager2");
        Map found=call(HttpMethod.GET,"/api/v1/equipments?q=EQ-DEMO-A",null,operator).getBody();
        assertThat((List)found.get("items")).hasSize(1);
        var headers=new HttpHeaders(); headers.setBearerAuth(operator);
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
    @Test void recordsCareSchedulesExecutionsAndInspectionsWithScopeAndVersions(){
        String operator=token("manager2"),tech=token("technician"),staff=token("staff");long eq=createEquipment(operator);String today=java.time.LocalDate.now().toString();
        var warranty=Map.of("equipmentId",eq,"startDate",today,"endDate",today);
        assertThat(call(HttpMethod.POST,"/api/v1/care/warranties",warranty,staff).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        created("/api/v1/care/warranties",warranty,operator);
        assertThat(call(HttpMethod.POST,"/api/v1/care/warranties",Map.of("equipmentId",eq,"startDate",today,"endDate","2020-01-01"),operator).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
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
    @Test void issuesEarliestValidLotsAndTracesToReceivingWard(){
        String operator=token("manager2");
        String suffix=UUID.randomUUID().toString();
        long item=key(created("/api/v1/administration/catalogs/supply-categories",Map.of("code","LOT-"+suffix,"name","Vật tư thử lô"),operator));
        String receipt="/api/v1/stock/receipt",allocate="/api/v1/stock/allocate";
        var today=java.time.LocalDate.now(java.time.ZoneId.of("Asia/Ho_Chi_Minh"));
        for(int days:new int[]{60,-1,0}){
            var payload=new HashMap<String,Object>(Map.of("supplyCategoryId",item,"quantity",3,"lotNumber",suffix+days,
                "expiryDate",today.plusDays(days).toString(),"reference","Nhập lô","requestKey",UUID.randomUUID().toString()));
            created(receipt,payload,operator);
            created(receipt,payload,operator);
            payload.put("lotNumber","OTHER");
            assertThat(call(HttpMethod.POST,receipt,payload,operator).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        }
        var issue=new HashMap<String,Object>(Map.of("supplyCategoryId",item,"quantity",5,"reference","Cấp khoa A","departmentId",id("departments","KHOA-A"),"requestKey",suffix));
        created(allocate,issue,operator);
        created(allocate,issue,operator);
        issue.put("requestKey",UUID.randomUUID().toString());issue.put("quantity",2);
        assertThat(call(HttpMethod.POST,allocate,issue,operator).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        var trace=(List<Map>)call(HttpMethod.GET,"/api/v1/stock/lot-trace?q="+suffix,null,operator).getBody().get("items");
        assertThat(trace).hasSize(5);
        assertThat(trace.stream().filter(x->"ALLOCATION".equals(x.get("kind"))).toList())
            .allSatisfy(x->assertThat(x.get("departmentName")).isNotNull())
            .extracting(x->x.get("lotNumber"),x->x.get("quantity")).containsExactlyInAnyOrder(tuple(suffix+"0",3),tuple(suffix+"60",2));
        assertThat(jdbc.queryForObject("SELECT remaining FROM stock_lots WHERE lot_number=?",Integer.class,suffix+"-1")).isEqualTo(3);
        assertThat(jdbc.queryForObject("SELECT quantity_in_stock FROM supplies_inventory WHERE supply_category_id=?",Integer.class,item)).isEqualTo(4);
        assertThat(call(HttpMethod.GET,"/api/v1/stock/lots?q="+suffix,null,token("staff")).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
    @Test void stockRetriesAreIdempotentAndConcurrentAllocationsCannotOverdraw() throws Exception{
        String operator=token("manager2"),staff=token("staff");Map category=created("/api/v1/administration/catalogs/supply-categories",Map.of("code","VT-"+UUID.randomUUID(),"name","Vật tư test"),operator);long id=key(category);
        Map receipt=Map.of("supplyCategoryId",id,"quantity",10,"reference","Nhập thử","requestKey",UUID.randomUUID().toString());
        created("/api/v1/stock/receipt",receipt,operator);created("/api/v1/stock/receipt",receipt,operator);
        assertThat(jdbc.queryForObject("SELECT quantity_in_stock FROM supplies_inventory WHERE supply_category_id=?",Integer.class,id)).isEqualTo(10);
        assertThat(call(HttpMethod.POST,"/api/v1/stock/receipt",receipt,staff).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        try(var executor=Executors.newFixedThreadPool(2)){
            Callable<Integer> allocate=()->call(HttpMethod.POST,"/api/v1/stock/allocate",Map.of("supplyCategoryId",id,"quantity",7,"departmentId",id("departments","KHOA-A"),"reference","Cấp thử","requestKey",UUID.randomUUID().toString()),operator).getStatusCode().value();
            var rs=executor.invokeAll(List.of(allocate,allocate),15,TimeUnit.SECONDS);assertThat(List.of(rs.get(0).get(),rs.get(1).get())).containsExactlyInAnyOrder(201,409);
        }
        assertThat(jdbc.queryForObject("SELECT quantity_in_stock FROM supplies_inventory WHERE supply_category_id=?",Integer.class,id)).isEqualTo(3);
        assertThat(jdbc.queryForObject("SELECT sum(CASE WHEN kind='ALLOCATION' THEN -quantity ELSE quantity END) FROM stock_movements WHERE supply_category_id=?",Integer.class,id)).isEqualTo(3);
    }
    @Test void catalogsProtectVersionsAndDepartmentHierarchyCannotCycle(){
        String operator=token("manager2"),staff=token("staff");Map c=created("/api/v1/administration/catalogs/categories",Map.of("code","CAT-"+UUID.randomUUID(),"name","Nhóm mới"),operator);
        var update=new HashMap(c);update.put("name","Tên đã sửa");assertThat(call(HttpMethod.PUT,"/api/v1/administration/catalogs/categories/"+key(c),update,operator).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.PUT,"/api/v1/administration/catalogs/categories/"+key(c),update,operator).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.POST,"/api/v1/administration/catalogs/categories",Map.of("code","X","name","Không được"),staff).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST,"/api/v1/administration/catalogs/users",Map.of("name","Injection"),operator).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        Map dep=created("/api/v1/departments",Map.of("code","D-"+UUID.randomUUID(),"name","Không vòng lặp"),operator);var cyclic=new HashMap(dep);cyclic.put("parentDepartmentId",key(dep));assertThat(call(HttpMethod.PUT,"/api/v1/departments/"+key(dep),cyclic,operator).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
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
        String name="RESET_"+UUID.randomUUID().toString().replace("-","").toUpperCase();
        assertThat(call(HttpMethod.POST,"/api/v1/administration/roles",Map.of("name",name,"permissionIds",List.of(permission)),admin).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        // Existing custom grants from before the five-role split cannot reset passwords.
        long role=jdbc.queryForObject("INSERT INTO roles(name) VALUES(?) RETURNING id",Long.class,name);
        jdbc.update("INSERT INTO role_permissions(role_id,permission_id) VALUES(?,?)",role,permission);
        assertThat(call(HttpMethod.PUT,"/api/v1/administration/accounts/"+key(account)+"/roles",Map.of("roleIds",List.of(role)),admin).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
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
            statement.execute("INSERT INTO departments(code,name) VALUES('A','Khoa A'),('B','Khoa B')");
            statement.execute("INSERT INTO equipment_categories(code,name) VALUES('C','Loại mẫu')");
            statement.execute("INSERT INTO devices(category_id,code,name) VALUES(1,'D','Thiết bị mẫu')");
            statement.execute("INSERT INTO equipments(code,title,department_id,device_id) VALUES('E','Máy đang dùng',2,1)");
            statement.execute("INSERT INTO equipment_transfers(equipment_id,from_department_id,to_department_id,transfer_date,status) VALUES(1,1,2,now(),'DA_DUYET')");
            statement.execute("INSERT INTO repair_requests(equipment_id,requested_by_user_id,request_date,issue_description,status) VALUES(1,1,now(),'Phiếu lịch sử','DA_XU_LY')");
            statement.execute("INSERT INTO repairs(repair_request_id,equipment_id,start_date,completed_date,repair_details,result_status) VALUES(1,1,now(),now(),'Đã sửa','PHUC_HOI')");
            statement.execute("INSERT INTO maintenances(equipment_id,title,start_date) VALUES(1,'Kế hoạch cần xử lý',CURRENT_DATE),(1,'Kế hoạch đã đạt',CURRENT_DATE)");
            statement.execute("INSERT INTO maintenance_logs(maintenance_id,performed_date,result_status,notes) VALUES(1,now(),'KHONG_DAT','Lỗi nguồn'),(2,now()-interval '1 day','KHONG_DAT','Kết quả cũ'),(2,now(),'DAT','Đạt')");
            statement.execute("INSERT INTO equipment_inspections(equipment_id,inspection_date,next_inspection_date,certificate_number,result) VALUES(1,CURRENT_DATE,CURRENT_DATE,'KD-01','KHONG_DAT')");
            statement.execute("INSERT INTO procurement_requests(department_id,requested_by_user_id,title,request_date,status) VALUES(1,1,'Đề nghị cũ',CURRENT_DATE,'CHO_DUYET')");
        }
        org.flywaydb.core.Flyway.configure().dataSource(url,"postgres","").schemas("upgrade_probe").defaultSchema("upgrade_probe").load().migrate();
        assertThat(jdbc.queryForObject("SELECT username FROM upgrade_probe.users",String.class)).isEqualTo("existing");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM upgrade_probe.role_permissions",Integer.class)).isEqualTo(3);
        assertThat(jdbc.queryForObject("SELECT status FROM upgrade_probe.procurement_requests",String.class)).isEqualTo("CHO_THAM_DINH");
        assertThat(jdbc.queryForObject("SELECT balance_after FROM upgrade_probe.stock_movements WHERE kind='OPENING'",Integer.class)).isEqualTo(5);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM upgrade_probe.corrective_actions WHERE resolved_at IS NULL",Integer.class)).isEqualTo(2);
        assertThat(jdbc.queryForObject("SELECT reason FROM upgrade_probe.corrective_actions WHERE maintenance_log_id IS NOT NULL",String.class)).isEqualTo("Lỗi nguồn");
        assertThat(jdbc.queryForObject("SELECT status FROM upgrade_probe.equipment_transfers WHERE receipt_at IS NULL",String.class)).isEqualTo("DA_DUYET");
        assertThat(jdbc.queryForObject("SELECT status FROM upgrade_probe.repair_requests",String.class)).isEqualTo("DA_XU_LY");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM upgrade_probe.repairs WHERE reviewed_at IS NULL AND received_at IS NULL",Integer.class)).isEqualTo(1);
    }
    @Test void providerGroupsAndProjectReferencesSurviveEquipmentReads(){
        String operator=token("manager2");String suffix=UUID.randomUUID().toString();Map category=created("/api/v1/administration/catalogs/categories",Map.of("code","C-"+suffix,"name","Nhóm đối chiếu"),operator);
        Map provider=created("/api/v1/administration/catalogs/providers",Map.of("code","P-"+suffix,"name","Nhà cung cấp thử","email","vendor@example.test"),operator);
        assertThat(call(HttpMethod.PUT,"/api/v1/administration/catalogs/providers/"+key(provider)+"/categories",Map.of("version",0,"categoryIds",List.of(key(category))),operator).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        var linked=http.exchange("/api/v1/administration/catalogs/providers/"+key(provider)+"/categories",HttpMethod.GET,new HttpEntity<>(bearer(operator)),List.class);assertThat(linked.getBody()).hasSize(1);
        assertThat(call(HttpMethod.PUT,"/api/v1/administration/catalogs/providers/"+key(provider)+"/categories",Map.of("version",1,"categoryIds",List.of(999999999)),operator).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        Map project=created("/api/v1/administration/catalogs/projects",Map.of("code","PR-"+suffix,"name","Gói thầu thử","startDate","2026-01-01","endDate","2026-12-31"),operator);
        Map unit=created("/api/v1/administration/catalogs/units",Map.of("name","Bộ thử "+suffix),operator);
        Map type=created("/api/v1/administration/catalogs/device-types",Map.of("code","DV-"+suffix,"name","Chủng loại thử","categoryId",key(category)),operator);
        Map input=equipment("FULL-"+suffix);input.putAll(Map.of("projectId",key(project),"providerId",key(provider),"unitId",key(unit),"deviceId",key(type)));
        Map eq=created("/api/v1/equipments",input,operator);assertThat(eq.get("projectId")).isEqualTo((int)key(project));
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
        long dep=id("departments","KHOA-A"),eq=id("equipments","EQ-DEMO-A");String start=java.time.LocalDate.now().minusDays(3).toString();assertThat(call(HttpMethod.POST,"/api/v1/departments/"+dep+"/members",Map.of("userId",key(account),"startedOn",start),token("manager")).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        String staff=token(name);assertThat(call(HttpMethod.GET,"/api/v1/equipments/"+eq,null,staff).getStatusCode()).isEqualTo(HttpStatus.OK);
        long member=jdbc.queryForObject("SELECT id FROM department_users WHERE department_id=? AND user_id=?",Long.class,dep,key(account));String route="/api/v1/departments/"+dep+"/members/"+member+"/end";
        assertThat(call(HttpMethod.PUT,route,Map.of("endedOn",java.time.LocalDate.now().minusDays(5).toString()),token("manager")).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(call(HttpMethod.PUT,route,Map.of("endedOn",java.time.LocalDate.now().minusDays(1).toString()),token("manager")).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.GET,"/api/v1/equipments/"+eq,null,staff).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM department_users WHERE id=?",Integer.class,member)).isEqualTo(1);
    }
    @Test void stockRejectsChangedIdempotencyPayloadAndInvalidTargetsWithoutChangingBalance(){
        String operator=token("manager2");Map category=created("/api/v1/administration/catalogs/supply-categories",Map.of("code","VT-"+UUID.randomUUID(),"name","Vật tư ngoại lệ"),operator);long id=key(category);String requestKey=UUID.randomUUID().toString();
        created("/api/v1/stock/receipt",Map.of("supplyCategoryId",id,"quantity",10,"reference","Chứng từ","requestKey",requestKey),operator);
        assertThat(call(HttpMethod.POST,"/api/v1/stock/receipt",Map.of("supplyCategoryId",id,"quantity",11,"reference","Chứng từ","requestKey",requestKey),operator).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.POST,"/api/v1/stock/receipt",Map.of("supplyCategoryId",id,"quantity",-1,"reference","Sai","requestKey",UUID.randomUUID().toString()),operator).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(call(HttpMethod.POST,"/api/v1/stock/allocate",Map.of("supplyCategoryId",id,"quantity",1,"departmentId",id("departments","KHOA-A"),"equipmentId",id("equipments","EQ-DEMO-A"),"reference","Hai đích","requestKey",UUID.randomUUID().toString()),operator).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        var issue=new HashMap<String,Object>(Map.of("supplyCategoryId",id,"quantity",1,"reference","Thiếu khoa","requestKey",UUID.randomUUID().toString()));
        assertThat(call(HttpMethod.POST,"/api/v1/stock/allocate",issue,operator).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        issue.put("equipmentId",id("equipments","EQ-DEMO-A"));
        assertThat(call(HttpMethod.POST,"/api/v1/stock/allocate",issue,operator).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(jdbc.queryForObject("SELECT quantity_in_stock FROM supplies_inventory WHERE supply_category_id=?",Integer.class,id)).isEqualTo(10);
    }
    @Test void allowsExplicitLocalGatewayOriginWithoutOpeningCorsToOtherSites(){
        var headers=new HttpHeaders();headers.setOrigin("http://127.0.0.1:8081");headers.setAccessControlRequestMethod(HttpMethod.POST);headers.setAccessControlRequestHeaders(List.of("Authorization","Content-Type"));
        var allowed=http.exchange("/api/v1/equipments",HttpMethod.OPTIONS,new HttpEntity<>(headers),String.class);assertThat(allowed.getStatusCode()).isEqualTo(HttpStatus.OK);assertThat(allowed.getHeaders().getAccessControlAllowOrigin()).isEqualTo("http://127.0.0.1:8081");assertThat(allowed.getHeaders().getAccessControlAllowCredentials()).isFalse();
        headers.setOrigin("https://evil.example");assertThat(http.exchange("/api/v1/equipments",HttpMethod.OPTIONS,new HttpEntity<>(headers),String.class).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
    }
    @Test void failedInspectionHoldsEquipmentAcrossChartsUntilResolved() {
        String operator=token("manager2"), manager=token("manager"), tech=token("technician");
        long ward=key(created("/api/v1/departments",Map.of("code","R-"+UUID.randomUUID(),"name","Khoa kiểm định"),operator));
        var input=equipment("EQ-"+UUID.randomUUID());input.put("departmentId",ward);
        long eq=existingEquipment(input);
        String today=vn.edu.qltbyt.common.VietnamDate.today().toString();
        var inspection=new HashMap<String,Object>(Map.of("equipmentId",eq,"inspectionDate",today,"nextInspectionDate",today,
            "inspectionBody","Kiểm định mẫu","certificateNumber","KD-1","result","KHONG_DAT"));
        created("/api/v1/care/inspections",inspection,tech);
        Map current=call(HttpMethod.GET,"/api/v1/equipments/"+eq,null,manager).getBody();
        assertThat(current).containsEntry("status","TAM_NGUNG").containsEntry("openCorrectiveCount",1);
        assertThat(call(HttpMethod.GET,"/api/v1/equipments?departmentId="+ward+"&status=TAM_NGUNG",null,manager).getBody()).containsEntry("totalItems",1);
        List<Map> rows=(List<Map>)call(HttpMethod.GET,"/api/v1/equipments/status-by-department",null,manager).getBody().get("rows");
        assertThat(rows).filteredOn(x->((Number)x.get("departmentId")).longValue()==ward).singleElement()
            .satisfies(x->assertThat(x).containsEntry("inUse",0).containsEntry("suspended",1));
        String task="/api/v1/care/corrective-actions/"+jdbc.queryForObject("SELECT id FROM corrective_actions WHERE equipment_id=?",Long.class,eq);
        call(HttpMethod.POST,task+"/claim",Map.of("version",0,"dueDate",today),tech);
        inspection.put("result","DAT");inspection.put("certificateNumber","KD-2");
        created("/api/v1/care/inspections",inspection,tech);
        assertThat(call(HttpMethod.GET,"/api/v1/equipments/"+eq,null,operator).getBody()).containsEntry("status","TAM_NGUNG");
        assertThat(call(HttpMethod.POST,task+"/resolve",Map.of("version",1,"resolutionNote","Đã kiểm định lại"),tech).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.GET,"/api/v1/equipments/"+eq,null,operator).getBody()).containsEntry("status","DANG_SU_DUNG");
        assertThat(jdbc.queryForObject("SELECT department_id FROM equipments WHERE id=?",Long.class,eq)).isEqualTo(ward);
    }

    @Test void repairWaitsForPartsAndResumesWithHistoryOnSameRequest() {
        String operator=token("manager2"),tech=token("technician"),staff=token("staff");
        long eq=createEquipment(operator);
        String base="/api/v1/repair-requests/"+key(report(eq,staff));
        call(HttpMethod.POST,base+"/accept",null,tech);
        var date=vn.edu.qltbyt.common.VietnamDate.today();
        var completion=new HashMap<String,Object>(Map.of("version",1,"repairCost",10,"repairDetails","Đợi giao linh kiện",
                "resultStatus","CHUA_PHUC_HOI","nextStep","CHO_LINH_KIEN","followUpDate",date.minusDays(1).toString()));
        assertThat(call(HttpMethod.POST,base+"/complete",completion,tech).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        completion.put("followUpDate",date.plusDays(2).toString());
        var waiting=call(HttpMethod.POST,base+"/complete",completion,tech).getBody();
        assertThat(waiting).containsEntry("status","CHO_LINH_KIEN").containsEntry("followUpDate",date.plusDays(2).toString());
        assertThat(call(HttpMethod.POST,"/api/v1/repair-requests",Map.of("equipmentId",eq,"issueDescription","Trùng"),staff).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.POST,base+"/accept",null,staff).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST,base+"/accept",null,tech).getBody()).containsEntry("status","DANG_SUA");
        var done=call(HttpMethod.POST,base+"/complete",Map.of("version",3,"repairCost",1,"repairDetails","Đã thay","resultStatus","PHUC_HOI"),tech).getBody();
        assertThat(done).containsEntry("status","CHO_NGHIEM_THU");
        List attempts=(List)done.get("repairs");
        assertThat(attempts).hasSize(2);
        assertThat((Map)attempts.get(0)).containsEntry("nextStep","CHO_LINH_KIEN");
    }

    @Test void irreparableIsNotAutomaticLiquidation() {
        String operator=token("manager2"),tech=token("technician");
        long eq=createEquipment(operator);
        String base="/api/v1/repair-requests/"+key(report(eq,operator));
        call(HttpMethod.POST,base+"/accept",null,tech);
        var outcome=call(HttpMethod.POST,base+"/complete",Map.of("version",1,"repairCost",0,"repairDetails","Hãng ngừng hỗ trợ",
            "resultStatus","CHUA_PHUC_HOI","nextStep","KHONG_THE_SUA"),tech);
        assertThat(outcome.getBody()).containsEntry("status","KHONG_THE_SUA");
        assertThat(call(HttpMethod.POST,base+"/accept",null,tech).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.GET,"/api/v1/equipments/"+eq,null,operator).getBody()).containsEntry("status","HONG");
        assertThat(jdbc.queryForObject("SELECT count(*) FROM liquidations WHERE equipment_id=?",Long.class,eq)).isZero();
    }

    @Test void dueScheduleKeepsNextInspectionBeyondFirstHundredAndFiltersWithinScope() {
        String operator=token("manager2"), staff=token("staff");
        var input=equipment("SCHED-"+UUID.randomUUID());input.put("departmentId",id("departments","KHOA-B"));
        long eq=existingEquipment(input);
        var date=vn.edu.qltbyt.common.VietnamDate.today();
        jdbc.update("INSERT INTO warranties(equipment_id,start_date,end_date) SELECT ?,?::date-200,?::date-120+i FROM generate_series(1,100) i",eq,date,date);
        created("/api/v1/care/inspections",Map.of("equipmentId",eq,"inspectionDate",date.toString(),"nextInspectionDate",date.plusDays(1).toString(),
                "inspectionBody","Kiểm định mẫu","certificateNumber","KD-4","result","DAT"),operator);
        List legacy=http.exchange("/api/v1/care/due",HttpMethod.GET,new HttpEntity<>(bearer(operator)),List.class).getBody();
        assertThat(legacy).hasSizeGreaterThan(100);
        String route="/api/v1/care/due?page=0&size=100";
        var first=call(HttpMethod.GET,route,null,operator).getBody();
        assertThat(((Number)first.get("totalItems")).longValue()).isGreaterThan(100);
        assertThat((List)call(HttpMethod.GET,"/api/v1/care/due?page=1&size=100",null,operator).getBody().get("items")).isNotEmpty();
        String filter=route+"&kind=KIEM_DINH&period=next7";
        List<Map> rows=(List<Map>)call(HttpMethod.GET,filter,null,operator).getBody().get("items");
        assertThat(rows).anySatisfy(r->assertThat(r).containsEntry("equipmentCode",input.get("code")).containsEntry("timing","SAP_DEN"));
        List<Map> scoped=(List<Map>)call(HttpMethod.GET,filter,null,staff).getBody().get("items");
        assertThat(scoped).noneMatch(r->input.get("code").equals(r.get("equipmentCode")));
        assertThat(call(HttpMethod.GET,route+"&period=invalid",null,operator).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
    }
    @Test void commissioningRequiresIndependentAcceptanceAndReceivingWard() {
        String operator=token("manager2"),manager=token("manager"),staff=token("staff");
        Map eq=created("/api/v1/equipments",equipment("NEW-"+UUID.randomUUID()),operator);
        assertThat(eq).containsEntry("status","CHUA_SU_DUNG").containsEntry("commissioningStage","CHO_NGHIEM_THU");
        String path="/api/v1/equipments/"+key(eq)+"/commissioning/";
        var review=new HashMap<String,Object>(Map.of("version",0,"note","Chạy thử đạt","reference","NT-1",
                "documentsChecked",true,"trialPassed",true,"inspectionRequired",true));
        assertThat(call(HttpMethod.POST,path+"accept",review,operator).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST,path+"accept",review,manager).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.POST,path+"receive",review,staff).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.POST,path+"return",review,manager).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        review.put("version",1);
        var day=vn.edu.qltbyt.common.VietnamDate.today().toString();
        created("/api/v1/care/inspections",Map.of("equipmentId",key(eq),"inspectionDate",day,"nextInspectionDate",day,
            "inspectionBody","Đơn vị mẫu","certificateNumber","KD01","result","DAT"),operator);
        assertThat(call(HttpMethod.POST,path+"accept",review,manager).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        review.put("version",2);
        assertThat(call(HttpMethod.POST,path+"receive",review,operator).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST,path+"receive",review,staff).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.POST,path+"receive",review,staff).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.GET,"/api/v1/equipments/"+key(eq),null,staff).getBody()).containsEntry("status","DANG_SU_DUNG");
    }

    @Test void usageAndCostsAreSeparateAndScoped() {
        String operator=token("manager2"),manager=token("manager"),staff=token("staff");
        long eq=createEquipment(operator);
        var date=vn.edu.qltbyt.common.VietnamDate.today();
        String path="/api/v1/equipments/"+eq+"/usage";
        var log=new HashMap<String,Object>(Map.of("version",0,"usedOn",date.toString(),"plannedHours",8,"usedHours",6.5));
        assertThat(call(HttpMethod.POST,path,log,staff).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.POST,path,log,staff).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        log.put("usedOn",date.minusDays(1).toString());
        assertThat(call(HttpMethod.POST,path,log,staff).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        var req="/api/v1/repair-requests/"+key(report(eq,staff));
        call(HttpMethod.POST,req+"/accept",null,token("technician"));
        call(HttpMethod.POST,req+"/complete",Map.of("version",1,"repairCost",500,"repairDetails","Đã sửa","resultStatus","PHUC_HOI"),token("technician"));
        String url="/api/v1/equipments/performance?days=30";
        assertThat(call(HttpMethod.GET,url,null,staff).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        List<Map> rows=http.exchange(url,HttpMethod.GET,new HttpEntity<>(bearer(manager)),List.class).getBody();
        String code=jdbc.queryForObject("SELECT code FROM equipments WHERE id=?",String.class,eq);
        Map item=rows.stream().filter(x->code.equals(x.get("code"))).findFirst().orElseThrow();
        assertThat(((Number)item.get("cost")).doubleValue()).isEqualTo(500);
        assertThat(((Number)item.get("used")).doubleValue()).isEqualTo(13);
        assertThat(((Number)item.get("planned")).doubleValue()).isEqualTo(16);
    }

    @Test void recallBlocksLotAndAccountsForPreviousAllocations() {
        String operator=token("manager2"),tech=token("technician"),ref=UUID.randomUUID().toString();
        long category=key(created("/api/v1/administration/catalogs/supply-categories",Map.of("code",ref,"name","Vật tư thu hồi"),operator));
        String path="/api/v1/stock/";
        var receipt=new HashMap<String,Object>(Map.of("supplyCategoryId",category,"quantity",8,"reference",ref,
            "lotNumber",ref,"expiryDate",vn.edu.qltbyt.common.VietnamDate.today().plusDays(2).toString(),"requestKey",ref));
        created(path+"receipt",receipt,operator);
        var issue=new HashMap<String,Object>(Map.of("supplyCategoryId",category,"quantity",3,"reference",ref,
            "departmentId",id("departments","KHOA-A"),"requestKey",UUID.randomUUID().toString()));
        created(path+"allocate",issue,operator);
        var lot=(Map)((List)call(HttpMethod.GET,path+"lots?q="+ref,null,operator).getBody().get("items")).getFirst();
        String url=path+"lots/"+key(lot)+"/recall";
        var body=Map.of("reason","Lỗi lô","reference","TH01");
        assertThat(call(HttpMethod.POST,url,body,tech).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST,url,body,operator).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.POST,url,body,operator).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        issue.put("requestKey",UUID.randomUUID().toString());receipt.put("requestKey",UUID.randomUUID().toString());
        assertThat(call(HttpMethod.POST,path+"allocate",issue,operator).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.POST,path+"receipt",receipt,operator).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        List<Map> lines=(List<Map>)call(HttpMethod.GET,path+"lot-trace?q="+ref,null,operator).getBody().get("items");
        Map line=lines.stream().filter(r->"ALLOCATION".equals(r.get("kind"))).findFirst().orElseThrow();
        url=path+"lot-trace/"+key(line)+"/reconcile";
        assertThat(call(HttpMethod.POST,url,Map.of("returned",4,"note","Sai số lượng"),operator).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        var response=Map.of("returned",2,"note","Đã sử dụng 1");
        assertThat(call(HttpMethod.POST,url,response,operator).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.POST,url,response,operator).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(jdbc.queryForObject("SELECT remaining FROM stock_lots WHERE id=?",Integer.class,key(lot))).isEqualTo(5);
        List<Map> balances=(List<Map>)call(HttpMethod.GET,path+"balances?size=100",null,operator).getBody().get("items");
        assertThat(balances).anySatisfy(b->assertThat(b).containsEntry("code",ref).containsEntry("availableQuantity",0));
    }

    @Test void removedAssetWorkflowsDoNotExposeRoutesOrPermissions(){
        var manager=token("manager");
        for(String path:List.of("/api/v1/assets/procurements","/api/v1/assets/liquidations","/api/v1/assets/transfers","/api/v1/assets/inventories")){
            assertThat(call(HttpMethod.GET,path,null,manager).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(call(HttpMethod.POST,path,Map.of(),manager).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
            assertThat(call(HttpMethod.POST,path+"/1/approve",Map.of(),manager).getStatusCode()).isEqualTo(HttpStatus.NOT_FOUND);
        }
        assertThat(jdbc.queryForObject("SELECT count(*) FROM permissions WHERE name IN ('PROCUREMENT_REQUEST','ASSET_DECIDE')",Integer.class)).isZero();
    }

    @Test void separateAdministrationAndDirectorReadOnlyAccess(){
        var admin=token("admin");var director=token("director");
        assertThat(call(HttpMethod.GET,"/api/v1/administration/overview",null,admin).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.GET,"/api/v1/administration/overview",null,director).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        for(String who:List.of(admin,director)){
            assertThat(call(HttpMethod.POST,"/api/v1/equipments",equipment("NOT-ALLOWED"),who).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        }
        assertThat(call(HttpMethod.GET,"/api/v1/equipments",null,admin).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.GET,"/api/v1/equipments",null,director).getStatusCode()).isEqualTo(HttpStatus.OK);
    }

    @Test void archivePreservesHistoryAndRestoresOnlyWithCurrentVersion(){
        String manager=token("manager"),staff=token("staff"),director=token("director");
        String code="ARC-"+UUID.randomUUID();
        long eq=existingEquipment(equipment(code));
        String base="/api/v1/equipments", path=base+"/"+eq;
        var body=Map.of("version",0,"reason","Ngừng sử dụng");
        for(String who:List.of(staff,director))
            assertThat(call(HttpMethod.POST,path+"/archive",body,who).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST,path+"/archive",body,manager).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.GET,base+"?q="+code,null,manager).getBody()).containsEntry("totalItems",0);
        assertThat(call(HttpMethod.GET,base+"?archived=true&q="+code,null,manager).getBody()).containsEntry("totalItems",1);
        assertThat(call(HttpMethod.GET,base+"?archived=true",null,staff).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.GET,path,null,manager).getBody()).containsEntry("archiveReason","Ngừng sử dụng");
        assertThat(call(HttpMethod.GET,path+"/history",null,manager).getStatusCode()).isEqualTo(HttpStatus.OK);
        assertThat(call(HttpMethod.POST,"/api/v1/repair-requests",Map.of("equipmentId",eq,"priority","CAO","issueDescription","Thử ghi"),staff).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.PUT,path,equipment(code),manager).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.POST,path+"/restore",Map.of("version",0),manager).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(call(HttpMethod.POST,path+"/restore",Map.of("version",1),staff).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        assertThat(call(HttpMethod.POST,path+"/restore",Map.of("version",1),manager).getStatusCode()).isEqualTo(HttpStatus.NO_CONTENT);
        assertThat(call(HttpMethod.GET,path,null,staff).getBody()).containsEntry("status","DANG_SU_DUNG").containsEntry("version",2);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM operation_events WHERE entity_type='equipment' AND entity_id=? AND action IN ('ARCHIVED','RESTORED')",Integer.class,eq)).isEqualTo(2);
    }

    @Test void archiveRejectsActiveRepairs(){
        String manager=token("manager");
        long eq=createEquipment(manager);
        report(eq,manager);
        var version=jdbc.queryForObject("SELECT version FROM equipments WHERE id=?",Long.class,eq);
        assertThat(call(HttpMethod.POST,"/api/v1/equipments/"+eq+"/archive",Map.of("version",version,"reason","Không dùng"),manager).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
    }

    @Test void workbookImportIsAtomicAndUsesNormalCommissioning(){
        String manager=token("manager"),path="/api/v1/equipments/import";
        var first=equipment("XL-A");var second=equipment("XL-B");
        var batch=Map.of("rows",List.of(first,second));
        assertThat(call(HttpMethod.POST,path,batch,token("staff")).getStatusCode()).isEqualTo(HttpStatus.FORBIDDEN);
        second.put("code","XL-A");
        assertThat(call(HttpMethod.POST,path,batch,manager).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        second.put("code","XL-B");second.put("title"," ");
        assertThat(call(HttpMethod.POST,path,batch,manager).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        second.put("title","Máy thở");second.put("deviceId",99999999);
        assertThat(call(HttpMethod.POST,path,batch,manager).getStatusCode()).isEqualTo(HttpStatus.BAD_REQUEST);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM equipments WHERE code='XL-A'",Integer.class)).isZero();
        second.put("deviceId",first.get("deviceId"));
        assertThat(created(path,batch,manager)).containsEntry("created",2);
        assertThat(call(HttpMethod.POST,path,batch,manager).getStatusCode()).isEqualTo(HttpStatus.CONFLICT);
        assertThat(jdbc.queryForObject("SELECT count(*) FROM equipment_commissioning c JOIN equipments e ON e.id=c.equipment_id WHERE code IN ('XL-A','XL-B') AND stage='CHO_NGHIEM_THU'",Integer.class)).isEqualTo(2);
    }
}
