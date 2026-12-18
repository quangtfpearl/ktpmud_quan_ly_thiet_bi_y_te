package vn.edu.qltbyt.common;

import java.util.*;
import org.springframework.stereotype.Service;
import vn.edu.qltbyt.identity.*;

@Service
public class DomainSupport {
    private final Db db; private final AccessScope scope;
    public DomainSupport(Db db,AccessScope scope) {this.db=db;this.scope=scope;}
    public void department(CurrentUser u,long id) {
        String w=u.globalRead()?"true":"EXISTS(SELECT 1 FROM department_users du WHERE du.department_id=d.id AND du.user_id=:user AND du.started_on<=CURRENT_DATE AND (du.ended_on IS NULL OR du.ended_on>=CURRENT_DATE))";
        db.one("SELECT d.id FROM departments d WHERE d.id=:id AND "+w,Db.params("id",id,"user",u.id()));
    }
    public Map<String,Object> lockEquipment(CurrentUser u,long id,boolean retiredAllowed) {
        u.require("EQUIPMENT_READ");
        var e=db.one("SELECT e.* FROM equipments e WHERE e.id=:id AND "+scope.equipmentPredicate(u,"e")+" FOR UPDATE OF e",Db.params("id",id,"scopeUser",u.id()));
        if(e.get("archivedAt")!=null)throw ApiException.conflict("Máy đã xóa. Hãy khôi phục hồ sơ trước khi thao tác.");
        if(!retiredAllowed&&"DA_THANH_LY".equals(e.get("status")))throw ApiException.conflict("Thiết bị đã thanh lý.");
        return e;
    }
    public void available(long equipment) {
        if(db.scalar("SELECT count(*) FROM repair_requests WHERE equipment_id=:id AND status NOT IN ('DA_XU_LY','KHONG_THE_SUA')",Db.params("id",equipment))>0)throw ApiException.conflict("Cần kết thúc yêu cầu sửa chữa trước khi xử lý tài sản.");
    }
    public void version(Map<String,Object> row,long version) {if(Db.id(row,"version")!=version)throw ApiException.conflict("Dữ liệu đã thay đổi. Hãy tải lại trước khi lưu.");}
    public void reference(String table,Long id) {
        if(!Set.of("providers","departments","users","equipment_categories","devices","units","projects","supply_categories").contains(table))throw new IllegalArgumentException();
        if(id!=null&&db.find("SELECT id FROM "+table+" WHERE id=:id",Db.params("id",id)).isEmpty())throw ApiException.bad("Dữ liệu tham chiếu không tồn tại.");
    }
    public void event(CurrentUser u,String type,long id,String action,String detail) {
        db.update("INSERT INTO operation_events(entity_type,entity_id,action,actor_id,detail) VALUES(:type,:id,:action,:actor,:detail)",Db.params("type",type,"id",id,"action",action,"actor",u.id(),"detail",detail));
    }
}
