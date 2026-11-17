package vn.edu.qltbyt.catalog;

import java.util.*;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.*;
import vn.edu.qltbyt.common.Db;
import vn.edu.qltbyt.identity.CurrentUser;

@RestController @RequestMapping("/api/v1/catalogs")
public class CatalogController {
    private final Db db;
    public CatalogController(Db db) { this.db=db; }
    @GetMapping public Map<String,Object> all(@AuthenticationPrincipal CurrentUser user) {
        user.require("EQUIPMENT_READ");
        return Map.of("categories",db.list("SELECT * FROM equipment_categories ORDER BY id",Map.of()),
            "deviceTypes",db.list("SELECT * FROM devices ORDER BY id",Map.of()),
            "units",db.list("SELECT * FROM units ORDER BY id",Map.of()),
            "providers",db.list("SELECT id,code,name FROM providers WHERE is_active=true ORDER BY id",Map.of()),
            "projects",db.list("SELECT id,code,name FROM projects ORDER BY id",Map.of()),
            "supplyCategories",db.list("SELECT id,code,name,unit_id FROM supply_categories ORDER BY id",Map.of()));
    }
}
