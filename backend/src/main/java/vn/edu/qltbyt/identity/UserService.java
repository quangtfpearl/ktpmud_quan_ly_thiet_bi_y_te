package vn.edu.qltbyt.identity;

import java.nio.charset.StandardCharsets;
import java.util.*;
import jakarta.validation.constraints.*;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.qltbyt.common.*;

@Service
public class UserService {
    private final Db db; private final PasswordEncoder passwords;
    public UserService(Db db,PasswordEncoder passwords) { this.db=db; this.passwords=passwords; }
    public record CreateUser(@NotBlank @Size(max=255) String username,@NotBlank @Size(max=255) String displayName,
        @NotBlank @Email @Size(max=255) String email,@NotBlank @Size(min=12,max=72) String password,
        @NotEmpty @Size(max=5) Set<@NotBlank String> roles) {}
    public List<Map<String,Object>> list(CurrentUser user) { user.require("USER_MANAGE"); return db.list("SELECT id,username,display_name,email,is_active,created_at FROM users ORDER BY id LIMIT 100",Map.of()); }
    @Transactional
    public Map<String,Object> create(CurrentUser user,CreateUser input) {
        user.require("USER_MANAGE");
        CurrentUser.validateRoles(input.roles());
        if(input.roles().contains("ADMIN")&&!user.roles().contains("ADMIN"))throw ApiException.forbidden();
        if(input.password().getBytes(StandardCharsets.UTF_8).length>72) throw ApiException.bad("Mật khẩu không vượt quá 72 byte UTF-8.");
        for(String role:input.roles()) if(db.find("SELECT id FROM roles WHERE name=:name",Db.params("name",role)).isEmpty()) throw ApiException.bad("Vai trò không tồn tại.");
        long id=db.insert("INSERT INTO users(username,display_name,email,password,is_active) VALUES(:username,:name,:email,:password,true) RETURNING id",
            Db.params("username",input.username().trim(),"name",input.displayName().trim(),"email",input.email().trim(),"password",passwords.encode(input.password())));
        for(String role:input.roles()) db.update("INSERT INTO user_roles(user_id,role_id) SELECT :id,id FROM roles WHERE name=:name",Db.params("id",id,"name",role));
        return db.one("SELECT id,username,display_name,email,is_active FROM users WHERE id=:id",Db.params("id",id));
    }
    @Transactional
    public void active(CurrentUser actor,long id,boolean active) {
        actor.require("USER_MANAGE");
        db.list("SELECT pg_advisory_xact_lock(834971)",Map.of());
        if(!active && db.scalar("SELECT count(*) FROM user_roles ur JOIN roles r ON r.id=ur.role_id WHERE ur.user_id=:id AND r.name='ADMIN'",Db.params("id",id))>0 && db.scalar("SELECT count(*) FROM users u JOIN user_roles ur ON ur.user_id=u.id JOIN roles r ON r.id=ur.role_id WHERE u.is_active=true AND r.name='ADMIN' AND u.id<>:id",Db.params("id",id))==0) throw ApiException.conflict("Phải giữ ít nhất một quản trị viên hoạt động.");
        if(actor.id()==id && !active) throw ApiException.bad("Không thể tự khóa tài khoản đang thao tác.");
        if(db.update("UPDATE users SET is_active=:active,updated_at=now() WHERE id=:id",Db.params("id",id,"active",active))!=1) throw ApiException.missing();
        if(!active) {
            db.update("UPDATE user_devices SET is_active=false,revoked_at=now() WHERE user_id=:id",Db.params("id",id));
            db.update("UPDATE auth_refresh_tokens SET revoked_at=coalesce(revoked_at,now()),revoked_reason=coalesce(revoked_reason,'ACCOUNT_DISABLED') WHERE user_id=:id",Db.params("id",id));
        }
    }
}
