package vn.edu.qltbyt.organization;

import java.time.LocalDate;
import java.util.*;
import jakarta.validation.constraints.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.qltbyt.common.*;
import vn.edu.qltbyt.identity.*;

@Service
public class OrganizationService {
    private final Db db;
    public OrganizationService(Db db) { this.db=db; }
    public record DepartmentInput(@NotBlank @Size(max=50) String code,@NotBlank @Size(max=255) String name,@Size(max=255) String address,@Email @Size(max=255) String email,@Size(max=20) String phone,@Positive Long parentDepartmentId,@Positive Long managerUserId,@PositiveOrZero Long version) {}
    public List<Map<String,Object>> departments(CurrentUser user) {
        user.require("EQUIPMENT_READ");
        if(user.globalRead()) return db.list("SELECT id,code,name,address,email,phone,parent_department_id,manager_user_id,version FROM departments ORDER BY id",Map.of());
        return db.list("""
            SELECT d.id,d.code,d.name,d.address,d.email,d.phone,d.parent_department_id,d.manager_user_id,d.version FROM departments d
            WHERE EXISTS(SELECT 1 FROM department_users du WHERE du.department_id=d.id AND du.user_id=:id
              AND du.started_on<=CURRENT_DATE AND (du.ended_on IS NULL OR du.ended_on>=CURRENT_DATE)) ORDER BY d.id
            """,Db.params("id",user.id()));
    }
    @Transactional public Map<String,Object> create(CurrentUser user,DepartmentInput i) {
        user.require("DEPARTMENT_MANAGE");
        references(i);long id=db.insert("INSERT INTO departments(code,name,address,email,phone,parent_department_id,manager_user_id) VALUES(:code,:name,:address,:email,:phone,:parent,:manager) RETURNING id",params(i));
        return db.one("SELECT * FROM departments WHERE id=:id",Db.params("id",id));
    }
    @Transactional public Map<String,Object> update(CurrentUser user,long id,DepartmentInput i) {
        user.require("DEPARTMENT_MANAGE"); var p=params(i); p.put("id",id);
        db.list("SELECT pg_advisory_xact_lock(834972)",Map.of());references(i);
        var old=db.one("SELECT * FROM departments WHERE id=:id FOR UPDATE",Db.params("id",id));
        if(i.version()==null||Db.id(old,"version")!=i.version())throw ApiException.conflict("Khoa đã thay đổi. Hãy tải lại dữ liệu.");
        if(i.parentDepartmentId()!=null && db.scalar("WITH RECURSIVE tree AS (SELECT id,parent_department_id FROM departments WHERE id=:parent UNION SELECT d.id,d.parent_department_id FROM departments d JOIN tree t ON d.id=t.parent_department_id) SELECT count(*) FROM tree WHERE id=:id",Db.params("parent",i.parentDepartmentId(),"id",id))>0)throw ApiException.bad("Cơ cấu khoa phòng không được tạo vòng lặp.");
        if(db.update("UPDATE departments SET code=:code,name=:name,address=:address,email=:email,phone=:phone,parent_department_id=:parent,manager_user_id=:manager,version=version+1 WHERE id=:id",p)!=1) throw ApiException.missing();
        return db.one("SELECT * FROM departments WHERE id=:id",Db.params("id",id));
    }
    @Transactional
    public void membership(CurrentUser user,long department,long target,LocalDate start) {
        user.require("DEPARTMENT_MANAGE");
        if(db.find("SELECT id FROM departments WHERE id=:id",Db.params("id",department)).isEmpty()) throw ApiException.bad("Khoa không tồn tại.");
        db.one("SELECT id FROM users WHERE id=:id FOR UPDATE",Db.params("id",target));
        if(db.scalar("SELECT count(*) FROM department_users WHERE department_id=:department AND user_id=:user AND (ended_on IS NULL OR ended_on>=:start)",Db.params("department",department,"user",target,"start",start))>0) throw ApiException.conflict("Thời kỳ phân công bị trùng hoặc chồng lấn.");
        db.update("INSERT INTO department_users(department_id,user_id,started_on) VALUES(:department,:user,:start)",Db.params("department",department,"user",target,"start",start));
    }
    public List<Map<String,Object>> members(CurrentUser u,long department){u.require("DEPARTMENT_MANAGE");return db.list("SELECT du.*,u.display_name,u.username FROM department_users du JOIN users u ON u.id=du.user_id WHERE du.department_id=:id ORDER BY du.id DESC",Db.params("id",department));}
    @Transactional public void end(CurrentUser u,long department,long member,LocalDate end){u.require("DEPARTMENT_MANAGE");var row=db.one("SELECT * FROM department_users WHERE id=:member AND department_id=:dep FOR UPDATE",Db.params("member",member,"dep",department));if(row.get("endedOn")!=null)throw ApiException.conflict("Phân công đã kết thúc.");if(end.isBefore((LocalDate)row.get("startedOn")))throw ApiException.bad("Ngày kết thúc phải từ ngày bắt đầu trở đi.");db.update("UPDATE department_users SET ended_on=:end WHERE id=:id",Db.params("end",end,"id",member));}
    private void references(DepartmentInput i){if(i.parentDepartmentId()!=null)db.one("SELECT id FROM departments WHERE id=:id",Db.params("id",i.parentDepartmentId()));if(i.managerUserId()!=null)db.one("SELECT id FROM users WHERE id=:id AND is_active=true",Db.params("id",i.managerUserId()));}
    private Map<String,Object> params(DepartmentInput i) { return Db.params("code",i.code().trim(),"name",i.name().trim(),"address",i.address(),"email",i.email(),"phone",i.phone(),"parent",i.parentDepartmentId(),"manager",i.managerUserId()); }
}
