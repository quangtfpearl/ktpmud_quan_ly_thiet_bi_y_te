package vn.edu.qltbyt.identity;

import java.util.Set;
import vn.edu.qltbyt.common.ApiException;

public record CurrentUser(long id, String username, long sessionId, Set<String> roles, Set<String> permissions) {
    public boolean globalRead() { return roles.contains("ADMIN") || roles.contains("EQUIPMENT_MANAGER") || roles.contains("TECHNICIAN"); }
    public void require(String permission) { if (!permissions.contains(permission)) throw ApiException.forbidden(); }
}
