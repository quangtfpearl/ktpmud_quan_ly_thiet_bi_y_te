package vn.edu.qltbyt.config;

import java.nio.charset.StandardCharsets;
import java.util.*;
import javax.sql.DataSource;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.datasource.init.ResourceDatabasePopulator;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.qltbyt.common.Db;

@Component @org.springframework.core.annotation.Order(10)
public class DemoData implements ApplicationRunner {
    private final Db db; private final PasswordEncoder passwords; private final boolean enabled; private final String password;
    private final DataSource dataSource;
    private final boolean hospitalDemo;
    public DemoData(Db db,PasswordEncoder passwords,DataSource dataSource,
                    @Value("${app.demo-enabled}") boolean enabled,@Value("${app.demo-password}") String password,
                    @Value("${spring.datasource.url}") String databaseUrl) {
        this.db=db; this.passwords=passwords; this.enabled=enabled; this.password=password;
        this.dataSource=dataSource;
        this.hospitalDemo="jdbc:postgresql://127.0.0.1:54329/qltbyt_hospital_demo".equals(databaseUrl);
    }
    @Override @Transactional public void run(ApplicationArguments args) {
        if(!enabled) return;
        if(password.length()<12 || password.getBytes(StandardCharsets.UTF_8).length>72) throw new IllegalStateException("APP_DEMO_PASSWORD must have 12–72 UTF-8 bytes");
        if(db.scalar("SELECT count(*) FROM users",Map.of())>0) {
            if(hospitalDemo && db.scalar("SELECT count(*) FROM users WHERE username IN ('director','manager2')",Map.of())<2) seedReviewers(passwords.encode(password));
            return;
        }
        var all=List.of("USER_MANAGE","DEPARTMENT_MANAGE","CATALOG_MANAGE","EQUIPMENT_READ","EQUIPMENT_WRITE","EQUIPMENT_ASSIGN","REPAIR_REQUEST","REPAIR_PROCESS","REPAIR_READ","REPAIR_REVIEW","REPAIR_RECEIVE","ASSET_RECEIVE","CARE_WRITE","ASSET_MANAGE","PROCUREMENT_REQUEST","STOCK_READ","STOCK_MANAGE");
        Map<String,List<String>> grants=Map.of(
            "ADMIN",List.of("USER_MANAGE"),
            "EQUIPMENT_MANAGER",List.of("DEPARTMENT_MANAGE","CATALOG_MANAGE","EQUIPMENT_READ","EQUIPMENT_WRITE","EQUIPMENT_ASSIGN","REPAIR_REQUEST","REPAIR_READ","REPAIR_REVIEW","CARE_WRITE","ASSET_MANAGE","PROCUREMENT_REQUEST","STOCK_READ","STOCK_MANAGE"),
            "DEPARTMENT_STAFF",List.of("EQUIPMENT_READ","REPAIR_REQUEST","REPAIR_READ","REPAIR_RECEIVE","ASSET_RECEIVE","PROCUREMENT_REQUEST"),
            "TECHNICIAN",List.of("EQUIPMENT_READ","REPAIR_REQUEST","REPAIR_PROCESS","REPAIR_READ","CARE_WRITE","STOCK_READ"));
        for(String permission:all) db.update("INSERT INTO permissions(name) VALUES(:name) ON CONFLICT DO NOTHING",Db.params("name",permission));
        for(var role:grants.entrySet()) {
            db.update("INSERT INTO roles(name) VALUES(:name) ON CONFLICT DO NOTHING",Db.params("name",role.getKey()));
            for(String permission:role.getValue()) db.update("INSERT INTO role_permissions(role_id,permission_id) SELECT r.id,p.id FROM roles r,permissions p WHERE r.name=:role AND p.name=:permission ON CONFLICT DO NOTHING",Db.params("role",role.getKey(),"permission",permission));
        }
        String encoded=passwords.encode(password);
        for(var user:Map.of("admin","ADMIN","manager","EQUIPMENT_MANAGER","staff","DEPARTMENT_STAFF","technician","TECHNICIAN").entrySet()) {
            long id=db.insert("INSERT INTO users(username,display_name,email,password,is_active) VALUES(:name,:name,:email,:password,true) RETURNING id",Db.params("name",user.getKey(),"email",user.getKey()+"@example.test","password",encoded));
            db.update("INSERT INTO user_roles(user_id,role_id) SELECT :user,id FROM roles WHERE name=:role",Db.params("user",id,"role",user.getValue()));
        }
        seedReviewers(encoded);
        long a=db.insert("INSERT INTO departments(code,name) VALUES('KHOA-A','Khoa mẫu A') RETURNING id",Map.of());
        long b=db.insert("INSERT INTO departments(code,name) VALUES('KHOA-B','Khoa mẫu B') RETURNING id",Map.of());
        db.update("INSERT INTO department_users(department_id,user_id,started_on) SELECT :department,id,CURRENT_DATE-1 FROM users WHERE username='staff'",Db.params("department",a));
        long category=db.insert("INSERT INTO equipment_categories(code,name) VALUES('CAT-DEMO','Nhóm thiết bị mẫu') RETURNING id",Map.of());
        long type=db.insert("INSERT INTO devices(code,name,category_id) VALUES('DEV-DEMO','Chủng loại mẫu',:category) RETURNING id",Db.params("category",category));
        db.update("INSERT INTO units(name) VALUES('Cái')",Map.of());
        db.update("INSERT INTO providers(code,name,is_active) VALUES('NCC-DEMO','Nhà cung cấp mẫu',true)",Map.of());
        db.update("INSERT INTO equipments(code,title,department_id,device_id,status) VALUES('EQ-DEMO-A','Thiết bị mẫu khoa A',:department,:type,'DANG_SU_DUNG')",Db.params("department",a,"type",type));
        db.update("INSERT INTO equipments(code,title,department_id,device_id,status) VALUES('EQ-DEMO-B','Thiết bị mẫu khoa B',:department,:type,'DANG_SU_DUNG')",Db.params("department",b,"type",type));
        if (hospitalDemo) {
            var sample = new ResourceDatabasePopulator(new ClassPathResource("demo/hospital.sql"));
            sample.setSqlScriptEncoding("UTF-8");
            sample.execute(dataSource);
        }
    }

    void seedOnlineReviewers() {
        if(password.length()<12 || password.getBytes(StandardCharsets.UTF_8).length>72)
            throw new IllegalStateException("Configure the online demo password before adding the two demo accounts");
        seedReviewers(passwords.encode(password));
    }
    private void seedReviewers(String encoded) {
        for(String name:List.of("manager2","director")){
            boolean director=name.equals("director");
            db.update("""
                WITH added AS (
                    INSERT INTO users(username,display_name,email,password,is_active)
                    VALUES(:name,:display,:email,:password,true) ON CONFLICT DO NOTHING RETURNING id
                )
                INSERT INTO user_roles(user_id,role_id)
                SELECT added.id,r.id FROM added CROSS JOIN roles r WHERE r.name=:role
                """,Db.params("name",name,"display",director?"Ban giám đốc":"Quản lý thiết bị 2",
                    "email",name+"@example.test","password",encoded,"role",director?"DIRECTOR":"EQUIPMENT_MANAGER"));
        }
    }
}
