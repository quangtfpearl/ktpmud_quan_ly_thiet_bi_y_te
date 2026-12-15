package vn.edu.qltbyt.identity;

import java.util.Set;
import vn.edu.qltbyt.common.ApiException;

public record CurrentUser(long id, String username, long sessionId, Set<String> roles, Set<String> permissions) {
    public CurrentUser {
        // Keep legacy accounts with mixed roles within one decision boundary.
        if (roles.contains("ADMIN")) permissions = permissions.stream().filter("USER_MANAGE"::equals).collect(java.util.stream.Collectors.toUnmodifiableSet());
        else if (roles.contains("DIRECTOR")) permissions = permissions.stream().filter(Set.of("EQUIPMENT_READ","REPAIR_READ","ASSET_DECIDE")::contains).collect(java.util.stream.Collectors.toUnmodifiableSet());
        else if (permissions.contains("USER_MANAGE") || permissions.contains("ASSET_DECIDE"))
            permissions=permissions.stream().filter(p->!p.equals("USER_MANAGE") && !p.equals("ASSET_DECIDE")).collect(java.util.stream.Collectors.toUnmodifiableSet());
    }
    public static void validateRoles(Set<String> names){
        if(names.size()>1 && (names.contains("ADMIN") || names.contains("DIRECTOR")))
            throw ApiException.bad("Quản trị hệ thống và Ban giám đốc phải dùng tài khoản riêng.");
    }
    public boolean director(){return roles.contains("DIRECTOR") && permissions.contains("ASSET_DECIDE");}
    public void requireOverview(){if(!director())require("ASSET_MANAGE");}
    public boolean globalRead() { return director() || roles.contains("EQUIPMENT_MANAGER") || roles.contains("TECHNICIAN"); }
    public void require(String permission) { if (!permissions.contains(permission)) throw ApiException.forbidden(); }
}
