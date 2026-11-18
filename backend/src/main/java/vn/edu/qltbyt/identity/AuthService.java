package vn.edu.qltbyt.identity;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.time.Instant;
import java.time.temporal.ChronoUnit;
import java.util.*;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.security.oauth2.jose.jws.MacAlgorithm;
import org.springframework.security.oauth2.jwt.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.qltbyt.common.*;

@Service
public class AuthService {
    private final Db db;
    private final PasswordEncoder passwords;
    private final JwtEncoder encoder;
    private final String dummyHash;
    private final int accessMinutes;
    private final int refreshDays;
    private final SecureRandom random = new SecureRandom();
    public AuthService(Db db, PasswordEncoder passwords, JwtEncoder encoder,
            @Value("${app.access-token-minutes}") int accessMinutes, @Value("${app.refresh-token-days}") int refreshDays) {
        this.db=db; this.passwords=passwords; this.encoder=encoder; this.accessMinutes=accessMinutes; this.refreshDays=refreshDays;
        dummyHash=passwords.encode(UUID.randomUUID().toString());
    }
    public record TokenResponse(String accessToken, String refreshToken, String tokenType, long expiresIn, Map<String,Object> user) {}
    @Transactional
    public TokenResponse login(String username, String password, String deviceName) {
        if (password.getBytes(StandardCharsets.UTF_8).length>72) throw ApiException.unauthenticated();
        var found=db.find("SELECT id, password, is_active FROM users WHERE lower(username)=lower(:username) FOR NO KEY UPDATE", Db.params("username", username));
        boolean valid=passwords.matches(password, found.map(row -> (String)row.get("password")).orElse(dummyHash));
        if (!valid || found.isEmpty() || !Boolean.TRUE.equals(found.get().get("isActive"))) throw ApiException.unauthenticated();
        long userId=Db.id(found.get(),"id");
        long deviceId=db.insert("""
            INSERT INTO user_devices(user_id,device_id,device_name,device_type,registered_at,last_seen_at,is_active)
            VALUES (:user,:key,:name,'WEB',now(),now(),true) RETURNING id
            """, Db.params("user",userId,"key",UUID.randomUUID().toString(),"name",deviceName));
        return issue(userId,deviceId,UUID.randomUUID().toString(),null);
    }
    @Transactional(noRollbackFor = ApiException.class)
    public TokenResponse refresh(String rawToken) {
        var initial=db.find("SELECT user_id,user_device_id FROM auth_refresh_tokens WHERE token_hash=:hash",Db.params("hash",hash(rawToken))).orElseThrow(ApiException::unauthenticated);
        long owner=Db.id(initial,"userId"), session=Db.id(initial,"userDeviceId");
        // Lock device before tokens: consistent with logout/account revocation.
        var device=db.one("SELECT is_active FROM user_devices WHERE id=:id AND user_id=:user FOR UPDATE",Db.params("id",session,"user",owner));
        var row=db.find("SELECT * FROM auth_refresh_tokens WHERE token_hash=:hash FOR UPDATE",Db.params("hash", hash(rawToken))).orElseThrow(ApiException::unauthenticated);
        long userId=Db.id(row,"userId"), deviceId=Db.id(row,"userDeviceId");
        if (row.get("revokedAt")!=null) { revoke(userId,deviceId,"REFRESH_TOKEN_REUSED"); throw ApiException.unauthenticated(); }
        if (!((Instant)row.get("expiresAt")).isAfter(Instant.now())) { revoke(userId,deviceId,"EXPIRED"); throw ApiException.unauthenticated(); }
        if (!Boolean.TRUE.equals(device.get("isActive"))) throw ApiException.unauthenticated();
        if (!Boolean.TRUE.equals(db.one("SELECT is_active FROM users WHERE id=:id",Db.params("id",userId)).get("isActive"))) {
            revoke(userId,deviceId,"ACCOUNT_DISABLED"); throw ApiException.unauthenticated();
        }
        long previous=Db.id(row,"id");
        db.update("UPDATE auth_refresh_tokens SET revoked_at=now(),last_used_at=now(),revoked_reason='ROTATED' WHERE id=:id",Db.params("id",previous));
        return issue(userId,deviceId,(String)row.get("tokenFamily"),previous);
    }
    @Transactional
    public void logout(CurrentUser user) { revoke(user.id(),user.sessionId(),"LOGOUT"); }
    public Optional<CurrentUser> current(long userId,long deviceId) {
        if (db.find("""
            SELECT u.id,u.username FROM users u JOIN user_devices d ON d.user_id=u.id
            WHERE u.id=:user AND d.id=:device AND u.is_active=true AND d.is_active=true
            """,Db.params("user",userId,"device",deviceId)).isEmpty()) return Optional.empty();
        var account=db.one("SELECT username FROM users WHERE id=:id",Db.params("id",userId));
        Set<String> roles=new HashSet<>(), permissions=new HashSet<>();
        db.list("SELECT r.name FROM roles r JOIN user_roles ur ON ur.role_id=r.id WHERE ur.user_id=:id",Db.params("id",userId)).forEach(row -> roles.add((String)row.get("name")));
        db.list("""
            SELECT DISTINCT p.name FROM permissions p JOIN role_permissions rp ON rp.permission_id=p.id
            JOIN user_roles ur ON ur.role_id=rp.role_id WHERE ur.user_id=:id
            """,Db.params("id",userId)).forEach(row -> permissions.add((String)row.get("name")));
        return Optional.of(new CurrentUser(userId,(String)account.get("username"),deviceId,Set.copyOf(roles),Set.copyOf(permissions)));
    }
    public Map<String,Object> profile(CurrentUser user) {
        var data=db.one("SELECT id,username,display_name,email,is_active FROM users WHERE id=:id",Db.params("id",user.id()));
        data.put("roles",user.roles()); data.put("permissions",user.permissions());
        return data;
    }
    private TokenResponse issue(long userId,long deviceId,String family,Long previous) {
        byte[] bytes=new byte[32]; random.nextBytes(bytes);
        String refresh=Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        Instant now=Instant.now();
        long tokenId=db.insert("""
            INSERT INTO auth_refresh_tokens(user_id,user_device_id,token_hash,token_family,expires_at,issued_at)
            VALUES(:user,:device,:hash,:family,:expires,:issued) RETURNING id
            """,Db.params("user",userId,"device",deviceId,"hash",hash(refresh),"family",family,"expires",now.plus(refreshDays,ChronoUnit.DAYS),"issued",now));
        if (previous!=null) db.update("UPDATE auth_refresh_tokens SET replaced_by_token_id=:next WHERE id=:id",Db.params("next",tokenId,"id",previous));
        var claims=JwtClaimsSet.builder().issuer("qltbyt-backend").subject(Long.toString(userId)).id(UUID.randomUUID().toString()).issuedAt(now)
            .expiresAt(now.plus(accessMinutes,ChronoUnit.MINUTES)).claim("sid",deviceId).build();
        String access=encoder.encode(JwtEncoderParameters.from(JwsHeader.with(MacAlgorithm.HS256).build(),claims)).getTokenValue();
        return new TokenResponse(access,refresh,"Bearer",accessMinutes*60L,profile(current(userId,deviceId).orElseThrow(ApiException::unauthenticated)));
    }
    private void revoke(long userId,long deviceId,String reason) {
        db.update("UPDATE user_devices SET is_active=false,revoked_at=now() WHERE id=:device AND user_id=:user",Db.params("user",userId,"device",deviceId));
        db.update("UPDATE auth_refresh_tokens SET revoked_at=coalesce(revoked_at,now()),revoked_reason=coalesce(revoked_reason,:reason) WHERE user_id=:user AND user_device_id=:device",Db.params("user",userId,"device",deviceId,"reason",reason));
    }
    private String hash(String token) {
        try { return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8))); }
        catch (java.security.NoSuchAlgorithmException ex) { throw new IllegalStateException(ex); }
    }
}
