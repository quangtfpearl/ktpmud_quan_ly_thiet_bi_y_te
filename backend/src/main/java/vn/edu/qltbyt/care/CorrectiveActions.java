package vn.edu.qltbyt.care;

import java.time.LocalDate;
import java.util.Map;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.qltbyt.common.*;
import vn.edu.qltbyt.identity.*;

@Service
public class CorrectiveActions {
    private final Db db;
    private final AccessScope scope;
    private final DomainSupport domain;

    public CorrectiveActions(Db db, AccessScope scope, DomainSupport domain) {
        this.db=db;
        this.scope=scope;
        this.domain=domain;
    }

    public PageResult<Map<String,Object>> list(CurrentUser user, Long equipmentId, int page, int size) {
        user.require("EQUIPMENT_READ");
        PageResult.validate(page,size);
        String from=" FROM corrective_actions c JOIN equipments e ON e.id=c.equipment_id JOIN departments d ON d.id=e.department_id LEFT JOIN users u ON u.id=c.assignee_id WHERE "+scope.equipmentPredicate(user,"e");
        if(equipmentId!=null) from+=" AND e.id=:equipment";
        String select="""
            SELECT c.*,e.code AS equipment_code,d.name AS department_name,u.display_name AS assignee_name,
                CASE WHEN c.inspection_id IS NULL THEN 'BAO_TRI' ELSE 'KIEM_DINH' END AS kind,
                CASE WHEN c.resolved_at IS NOT NULL THEN 'HOAN_THANH' WHEN e.status='DA_THANH_LY' THEN 'DA_THANH_LY'
                     WHEN c.assignee_id IS NULL THEN 'CHO_XU_LY' ELSE 'DANG_THUC_HIEN' END AS status
            """;
        var args=Db.params("scopeUser",user.id(),"equipment",equipmentId,"limit",size,"offset",(long)page*size);
        String order=" ORDER BY (c.resolved_at IS NOT NULL OR e.status='DA_THANH_LY'),c.due_date NULLS FIRST,c.opened_on,c.id LIMIT :limit OFFSET :offset";
        return PageResult.of(db.list(select+from+order,args),page,size,db.scalar("SELECT count(*)"+from,args));
    }

    @Transactional
    public void process(CurrentUser user,long id,String action,Map<String,Object> body) {
        user.require("CARE_WRITE");
        if(!action.equals("claim") && !action.equals("resolve")) throw ApiException.missing();
        var input=new Input(body);
        var visible=db.one("SELECT c.equipment_id FROM corrective_actions c JOIN equipments e ON e.id=c.equipment_id WHERE c.id=:id AND "+scope.equipmentPredicate(user,"e"),Db.params("id",id,"scopeUser",user.id()));
        domain.lockEquipment(user,Db.id(visible,"equipmentId"),false);
        var row=db.one("SELECT * FROM corrective_actions WHERE id=:id FOR UPDATE",Db.params("id",id));
        domain.version(row,input.version());
        if(row.get("resolvedAt")!=null) throw ApiException.conflict("Việc khắc phục đã đóng.");
        var args=Db.params("id",id,"actor",user.id());
        if(action.equals("claim")) {
            LocalDate due=input.date("dueDate",true);
            if(due.isBefore(VietnamDate.today())) throw ApiException.bad("Hạn xử lý phải từ hôm nay.");
            args.put("due",due);
            db.update("UPDATE corrective_actions SET assignee_id=:actor,due_date=:due,version=version+1 WHERE id=:id",args);
            domain.event(user,"corrective_actions",id,"CLAIMED",due.toString());
            return;
        }
        if(row.get("assigneeId")==null || Db.id(row,"assigneeId")!=user.id()) throw ApiException.conflict("Cần nhận phụ trách trước khi đóng việc.");
        boolean inspection=row.get("inspectionId")!=null;
        String evidence=inspection ? """
            SELECT n.id,n.result AS result FROM equipment_inspections n JOIN equipment_inspections f ON n.equipment_id=f.equipment_id
            WHERE f.id=:source AND (n.inspection_date,n.id)>(f.inspection_date,f.id) ORDER BY n.inspection_date DESC,n.id DESC LIMIT 1
            """ : """
            SELECT n.id,n.result_status AS result FROM maintenance_logs n JOIN maintenance_logs f ON n.maintenance_id=f.maintenance_id
            WHERE f.id=:source AND (n.performed_date,n.id)>(f.performed_date,f.id) ORDER BY n.performed_date DESC,n.id DESC LIMIT 1
            """;
        var verified=db.find(evidence,Db.params("source",row.get(inspection?"inspectionId":"maintenanceLogId")))
            .filter(r->"DAT".equals(r.get("result")))
            .orElseThrow(()->ApiException.conflict("Cần ghi kết quả kiểm tra lại đạt cho đúng thiết bị hoặc kế hoạch bảo trì."));
        args.put("proof",verified.get("id"));
        args.put("note",input.text("resolutionNote",500,true));
        String column=inspection?"verified_inspection_id":"verified_log_id";
        db.update("UPDATE corrective_actions SET resolved_at=now(),resolved_by=:actor,resolution_note=:note,"+column+"=:proof,version=version+1 WHERE id=:id",args);
        domain.event(user,"corrective_actions",id,"RESOLVED",null);
    }
}
