package vn.edu.qltbyt.identity;

import java.nio.charset.StandardCharsets;
import java.util.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.qltbyt.common.*;

@Service
public class AdministrationService {
    private final Db db;private final PasswordEncoder passwords;private final DomainSupport domain;
    public AdministrationService(Db db,PasswordEncoder passwords,DomainSupport domain){this.db=db;this.passwords=passwords;this.domain=domain;}
    private void admin(CurrentUser u){u.require("USER_MANAGE");if(!u.roles().contains("ADMIN"))throw ApiException.forbidden();}
    public PageResult<Map<String,Object>> people(CurrentUser u,String q,int page,int size,boolean accounts){
        if(accounts)u.require("USER_MANAGE");else if(Collections.disjoint(u.permissions(),Set.of("USER_MANAGE","DEPARTMENT_MANAGE","EQUIPMENT_ASSIGN")))throw ApiException.forbidden();
        PageResult.validate(page,size);String w=accounts?" WHERE true":" WHERE is_active=true";
        if(q!=null&&!q.isBlank())w+=" AND position(lower(:q) in lower(username || ' ' || display_name))>0";
        var p=Db.params("q",q,"limit",size,"offset",(long)page*size);
        var rows=db.list("SELECT id,username,display_name,display_name AS name,email,is_active FROM users"+w+" ORDER BY id LIMIT :limit OFFSET :offset",p);
        if(accounts)for(var row:rows)row.put("roles",db.list("SELECT r.id,r.name FROM roles r JOIN user_roles ur ON ur.role_id=r.id WHERE ur.user_id=:id ORDER BY r.id",Db.params("id",row.get("id"))));
        return PageResult.of(rows,page,size,db.scalar("SELECT count(*) FROM users"+w,p));
    }
    public List<Map<String,Object>> roles(CurrentUser u){u.require("USER_MANAGE");var rows=db.list("SELECT * FROM roles ORDER BY id",Map.of());for(var r:rows)r.put("permissions",db.list("SELECT p.id,p.name FROM permissions p JOIN role_permissions rp ON rp.permission_id=p.id WHERE rp.role_id=:id ORDER BY p.id",Db.params("id",r.get("id"))));return rows;}
    public List<Map<String,Object>> permissions(CurrentUser u){admin(u);return db.list("SELECT * FROM permissions ORDER BY name",Map.of());}
    @Transactional public void userRoles(CurrentUser u,long id,Map<String,Object> body){
        admin(u);var ids=new Input(body).ids("roleIds");if(ids.isEmpty())throw ApiException.bad("Cần ít nhất một vai trò.");
        db.list("SELECT pg_advisory_xact_lock(834971)",Map.of());db.one("SELECT id FROM users WHERE id=:id FOR UPDATE",Db.params("id",id));
        long adminId=db.scalar("SELECT id FROM roles WHERE name='ADMIN'",Map.of());
        if(!ids.contains(adminId)&&db.scalar("SELECT count(*) FROM user_roles WHERE user_id=:id AND role_id=:role",Db.params("id",id,"role",adminId))>0)lastAdmin(id);
        if(id==u.id()&&!ids.contains(adminId))throw ApiException.bad("Không thể tự bỏ vai trò quản trị đang sử dụng.");
        Set<String> names=new HashSet<>();
        for(long role:ids)names.add((String)db.one("SELECT name FROM roles WHERE id=:id",Db.params("id",role)).get("name"));
        CurrentUser.validateRoles(names);
        db.update("DELETE FROM user_roles WHERE user_id=:id",Db.params("id",id));for(long role:ids)db.update("INSERT INTO user_roles(user_id,role_id) VALUES(:id,:role)",Db.params("id",id,"role",role));domain.event(u,"users",id,"ROLES_CHANGED",null);
    }
    public void lastAdmin(long target){
        if(db.scalar("SELECT count(*) FROM user_roles ur JOIN roles r ON r.id=ur.role_id WHERE ur.user_id=:id AND r.name='ADMIN'",Db.params("id",target))==0)return;
        if(db.scalar("SELECT count(*) FROM users u JOIN user_roles ur ON ur.user_id=u.id JOIN roles r ON r.id=ur.role_id WHERE u.is_active=true AND r.name='ADMIN' AND u.id<>:id",Db.params("id",target))==0)throw ApiException.conflict("Phải giữ ít nhất một quản trị viên hoạt động.");
    }
    @Transactional public Map<String,Object> role(CurrentUser u,Long id,Map<String,Object> body){
        admin(u);Input in=new Input(body);String name=in.text("name",50,true);if(!name.matches("[A-Z][A-Z0-9_]{1,49}"))throw ApiException.bad("Tên vai trò dùng chữ hoa, số và dấu gạch dưới.");
        var ids=in.ids("permissionIds");if(ids.isEmpty())throw ApiException.bad("Cần ít nhất một quyền.");
        db.list("SELECT pg_advisory_xact_lock(834971)",Map.of());
        if(id!=null){var old=db.one("SELECT * FROM roles WHERE id=:id FOR UPDATE",Db.params("id",id));if(Set.of("ADMIN","DIRECTOR").contains(old.get("name")))throw ApiException.bad("Vai trò quản trị và Ban giám đốc được giữ cố định.");domain.version(old,in.version());if(!name.equals(old.get("name")))throw ApiException.bad("Không đổi mã vai trò đã tạo.");}
        for(long permission:ids){
            var p=db.one("SELECT name FROM permissions WHERE id=:id",Db.params("id",permission));
            if("USER_MANAGE".equals(p.get("name")))throw ApiException.bad("Quyền này chỉ dành cho vai trò hệ thống tương ứng.");
        }
        String description=in.text("description",255,false);
        if(id==null)id=db.insert("INSERT INTO roles(name,description) VALUES(:name,:description) RETURNING id",Db.params("name",name,"description",description));
        else db.update("UPDATE roles SET description=:description,version=version+1 WHERE id=:id",Db.params("id",id,"description",description));
        db.update("DELETE FROM role_permissions WHERE role_id=:id",Db.params("id",id));
        for(long permission:ids)db.update("INSERT INTO role_permissions(role_id,permission_id) VALUES(:id,:p)",Db.params("id",id,"p",permission));domain.event(u,"roles",id,"PERMISSIONS_CHANGED",null);return db.one("SELECT * FROM roles WHERE id=:id",Db.params("id",id));
    }
    public Map<String,Object> overview(CurrentUser u){
        admin(u);
        var summary=db.one("""
            SELECT count(*) AS accounts,count(*) FILTER(WHERE is_active) AS active_accounts,
                   (SELECT count(*) FROM roles) AS roles FROM users
            """,Map.of());
        summary.put("events",db.list("""
            SELECT e.id,e.entity_type,e.entity_id,e.action,e.occurred_at,u.username
            FROM operation_events e JOIN users u ON u.id=e.actor_id WHERE e.entity_type NOT IN ('procurements','liquidations','transfers','inventories') ORDER BY e.id DESC LIMIT 15
            """,Map.of()));
        return summary;
    }
    public List<Map<String,Object>> sessions(CurrentUser u){return db.list("SELECT id,device_name,device_type,platform,registered_at,last_seen_at,is_active,revoked_at,(id=:session) AS current_session FROM user_devices WHERE user_id=:user ORDER BY id DESC",Db.params("user",u.id(),"session",u.sessionId()));}
    @Transactional public void revoke(CurrentUser u,long id){
        db.one("SELECT id FROM user_devices WHERE id=:id AND user_id=:user FOR UPDATE",Db.params("id",id,"user",u.id()));
        db.update("UPDATE user_devices SET is_active=false,revoked_at=coalesce(revoked_at,now()) WHERE id=:id",Db.params("id",id));
        db.update("UPDATE auth_refresh_tokens SET revoked_at=coalesce(revoked_at,now()),revoked_reason=coalesce(revoked_reason,'USER_REVOKED') WHERE user_device_id=:id",Db.params("id",id));
    }
    public Map<String,Object> profile(CurrentUser u){return db.one("SELECT id,username,display_name,email,phone,address FROM users WHERE id=:id",Db.params("id",u.id()));}
    @Transactional public Map<String,Object> profile(CurrentUser u,Map<String,Object> body){Input in=new Input(body);String email=in.text("email",255,true);if(!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))throw ApiException.bad("Email không hợp lệ.");db.update("UPDATE users SET display_name=:name,email=:email,phone=:phone,address=:address,updated_at=now() WHERE id=:id",Db.params("id",u.id(),"name",in.text("displayName",255,true),"email",email,"phone",in.text("phone",20,false),"address",in.text("address",255,false)));return profile(u);}
    @Transactional public void password(CurrentUser u,Map<String,Object> body){
        Input in=new Input(body);String old=in.secret("currentPassword"),next=in.secret("newPassword");
        if(next.length()<12||next.getBytes(StandardCharsets.UTF_8).length>72)throw ApiException.bad("Mật khẩu mới cần 12–72 byte UTF-8.");
        var row=db.one("SELECT password FROM users WHERE id=:id FOR UPDATE",Db.params("id",u.id()));if(!passwords.matches(old,(String)row.get("password")))throw ApiException.bad("Mật khẩu hiện tại chưa đúng.");
        db.update("UPDATE users SET password=:password,updated_at=now() WHERE id=:id",Db.params("password",passwords.encode(next),"id",u.id()));
        // Lock in the same order as refresh: devices, then tokens. Keep the current device.
        var other=db.list("SELECT id FROM user_devices WHERE user_id=:user AND id<>:current AND is_active=true ORDER BY id FOR UPDATE",Db.params("user",u.id(),"current",u.sessionId()));
        for(var device:other)revoke(u,Db.id(device,"id"));
    }
    @org.springframework.beans.factory.annotation.Value("${RENDER_EXTERNAL_HOSTNAME:}")
    private String renderHostname;

    // One reset per confirmed demonstration account, only during the maintenance window.
    private boolean demoReset(CurrentUser actor, long userId, Map<String,Object> body) {
        if (!"ktpmud-demo.onrender.com".equals(renderHostname)
                || !Boolean.TRUE.equals(body.get("demoResetOnce"))
                || !"admin".equals(actor.username()) || actor.id() == userId
                || !Set.of(2L, 3L, 4L, 5L, 6L, 7L, 10L).contains(userId)
                || !(body.get("targetUsername") instanceof String name)) return false;
        return db.scalar("""
            SELECT count(*) FROM users u
            WHERE u.id=:id AND u.username=:name AND lower(u.username)<>'admin' AND u.is_active
              AND CURRENT_TIMESTAMP < TIMESTAMPTZ '2026-12-18 12:35:00+00'
              AND NOT EXISTS (SELECT 1 FROM user_roles ur JOIN roles r ON r.id=ur.role_id
                              WHERE ur.user_id=u.id AND r.name='ADMIN')
              AND NOT EXISTS (SELECT 1 FROM operation_events
                              WHERE entity_type='users' AND entity_id=u.id AND action='PASSWORD_RESET'
                                AND detail='DEMO_ONCE_20261218')
            """, Db.params("id", userId, "name", name)) == 1;
    }
    @Transactional
    public void resetPassword(CurrentUser actor, long userId, Map<String,Object> body) {
        admin(actor);
        String next = new Input(body).secret("newPassword");
        var parameters = Db.params("id", userId);
        db.one("SELECT id FROM users WHERE id=:id FOR NO KEY UPDATE", parameters);
        boolean once = next.length() == 9 && !next.isBlank() && demoReset(actor, userId, body);
        if ((!once && next.length() < 12) || next.getBytes(StandardCharsets.UTF_8).length > 72) {
            throw ApiException.bad("Mật khẩu mới cần 12–72 byte UTF-8.");
        }
        // Refresh takes device locks before token locks. Reset uses the same order.
        db.list("SELECT id FROM user_devices WHERE user_id=:id ORDER BY id FOR UPDATE", parameters);
        db.update("UPDATE users SET password=:password,updated_at=now() WHERE id=:id",
            Db.params("id", userId, "password", passwords.encode(next)));
        db.update("UPDATE user_devices SET is_active=false,revoked_at=coalesce(revoked_at,now()) WHERE user_id=:id", parameters);
        db.update("UPDATE auth_refresh_tokens SET revoked_at=coalesce(revoked_at,now()),revoked_reason=coalesce(revoked_reason,'ADMIN_PASSWORD_RESET') WHERE user_id=:id", parameters);
        domain.event(actor, "users", userId, "PASSWORD_RESET", once ? "DEMO_ONCE_20261218" : null);
    }
}
