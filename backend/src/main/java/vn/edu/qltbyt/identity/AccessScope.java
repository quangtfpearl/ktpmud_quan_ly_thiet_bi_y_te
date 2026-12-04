package vn.edu.qltbyt.identity;

import org.springframework.stereotype.Service;
import vn.edu.qltbyt.common.*;

@Service
public class AccessScope {
    private final Db db;
    public AccessScope(Db db) { this.db=db; }
    public String equipmentPredicate(CurrentUser user,String alias) {
        return departmentPredicate(user, alias+".department_id");
    }
    public String departmentPredicate(CurrentUser user,String departmentColumn) {
        if (user.globalRead()) return "true";
        return "EXISTS (SELECT 1 FROM department_users du WHERE du.department_id="+departmentColumn+" AND du.user_id=:scopeUser AND du.started_on<=CURRENT_DATE AND (du.ended_on IS NULL OR du.ended_on>=CURRENT_DATE))";
    }
    public void equipment(CurrentUser user,long id) {
        user.require("EQUIPMENT_READ");
        if (db.find("SELECT e.id FROM equipments e WHERE e.id=:id AND "+equipmentPredicate(user,"e"),Db.params("id",id,"scopeUser",user.id())).isEmpty()) throw ApiException.missing();
    }
}
