package vn.edu.qltbyt.equipment;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.qltbyt.common.*;
import vn.edu.qltbyt.identity.*;

@Service
public class EquipmentLifecycle {
    private final Db db;
    private final DomainSupport domain;
    private final AccessScope scope;

    public EquipmentLifecycle(Db db, DomainSupport domain, AccessScope scope) {
        this.db=db;
        this.domain=domain;
        this.scope=scope;
    }

    private boolean member(CurrentUser user,long department) {
        return db.scalar("""
            SELECT count(*) FROM department_users WHERE user_id=:actor AND department_id=:department
              AND started_on<=:today AND (ended_on IS NULL OR ended_on>=:today)
            """,Db.params("actor",user.id(),"department",department,"today",VietnamDate.today()))>0;
    }

    public Map<String,Object> details(CurrentUser user,long id) {
        scope.equipment(user,id);
        var args=Db.params("id",id);
        var eq=db.one("SELECT department_id,status FROM equipment_operations WHERE id=:id",args);
        boolean local=member(user,Db.id(eq,"departmentId"));
        var result=db.find("""
            SELECT c.*,a.display_name AS creator,b.display_name AS reviewer,d.display_name AS receiver
            FROM equipment_commissioning c JOIN users a ON a.id=c.registered_by
            LEFT JOIN users b ON b.id=c.reviewed_by LEFT JOIN users d ON d.id=c.received_by
            WHERE c.equipment_id=:id
            """,args).orElseGet(LinkedHashMap::new);
        result.put("member",local);
        result.put("usage",db.list("""
            SELECT used_on,planned_hours,used_hours FROM equipment_usage
            WHERE equipment_id=:id AND department_id=:dep ORDER BY used_on DESC LIMIT 7
            """,Db.params("id",id,"dep",eq.get("departmentId"))));
        return result;
    }

    private Long inspection(long id,boolean required) {
        if(db.scalar("SELECT count(*) FROM corrective_actions WHERE equipment_id=:id AND resolved_at IS NULL",
                     Db.params("id",id))>0) throw ApiException.conflict("Máy còn việc khắc phục chưa đóng.");
        if(!required) return null;
        var row=db.find("""
            SELECT id,result,next_inspection_date FROM equipment_inspections
            WHERE equipment_id=:id ORDER BY inspection_date DESC,id DESC LIMIT 1
            """,Db.params("id",id)).filter(r->"DAT".equals(r.get("result")) &&
                !((LocalDate)r.get("nextInspectionDate")).isBefore(VietnamDate.today()))
                .orElseThrow(()->ApiException.conflict("Cần kết quả kiểm định đạt còn hiệu lực của chính máy này."));
        return Db.id(row,"id");
    }

    @Transactional
    public void act(CurrentUser user,long id,String action,Map<String,Object> body) {
        boolean receive=action.equals("receive");
        user.require(receive?"ASSET_RECEIVE":"ASSET_MANAGE");
        var eq=domain.lockEquipment(user,id,false);
        var in=new Input(body);
        domain.version(eq,in.version());
        var args=Db.params("id",id,"actor",user.id(),"note",in.text("note",350,true));
        var c=db.one("SELECT * FROM equipment_commissioning WHERE equipment_id=:id FOR UPDATE",args);
        if(!"CHUA_SU_DUNG".equals(eq.get("status"))) throw ApiException.conflict("Máy không ở trạng thái chờ đưa vào sử dụng.");
        if(receive) {
            if(!member(user,Db.id(eq,"departmentId"))) throw ApiException.forbidden();
            if(!"CHO_BAN_GIAO".equals(c.get("stage"))) throw ApiException.conflict("Cần nghiệm thu đạt trước khi bàn giao.");
            inspection(id,Boolean.TRUE.equals(c.get("inspectionRequired")));
            db.update("""
                UPDATE equipment_commissioning SET stage='DA_NHAN',received_at=now(),received_by=:actor,receipt_note=:note
                WHERE equipment_id=:id
                """,args);
        } else {
            if(Db.id(c,"registeredBy")==user.id()) throw ApiException.forbidden();
            if(!Set.of("CHO_NGHIEM_THU","CAN_BO_SUNG").contains(c.get("stage"))) throw ApiException.conflict("Đã nghiệm thu.");
            boolean pass=action.equals("accept");
            boolean required=pass && in.bool("inspectionRequired",true);
            if(pass && (!in.bool("documentsChecked",true) || !in.bool("trialPassed",true)))
                throw ApiException.bad("Cần xác nhận hồ sơ và chạy thử đạt.");
            args.put("proof",pass?inspection(id,required):null);
            args.put("required",required);
            args.put("ref",in.text("reference",120,true));
            args.put("stage",pass?"CHO_BAN_GIAO":"CAN_BO_SUNG");
            db.update("""
                UPDATE equipment_commissioning SET stage=:stage,inspection_required=:required,inspection_id=:proof,
                    reference=:ref,review_note=:note,reviewed_by=:actor,reviewed_at=now() WHERE equipment_id=:id
                """,args);
        }
        args.put("status",receive?"DANG_SU_DUNG":"CHUA_SU_DUNG");
        db.update("UPDATE equipments SET status=:status,version=version+1,updated_at=now() WHERE id=:id",args);
        domain.event(user,"equipment",id,"COMMISSION_"+action.toUpperCase(Locale.ROOT),
            (receive?"":args.get("ref")+" · ")+args.get("note"));
    }

    @Transactional
    public void logUsage(CurrentUser user,long id,Map<String,Object> body) {
        var eq=domain.lockEquipment(user,id,false);
        if(!user.permissions().contains("ASSET_MANAGE") &&
                !(user.permissions().contains("ASSET_RECEIVE") && member(user,Db.id(eq,"departmentId"))))
            throw ApiException.forbidden();
        var in=new Input(body);
        domain.version(eq,in.version());
        LocalDate day=in.date("usedOn",true);
        BigDecimal planned=in.money("plannedHours",true),used=in.money("usedHours",true);
        if(day.isAfter(VietnamDate.today()) || planned.signum()<=0 || planned.compareTo(BigDecimal.valueOf(24))>0 ||
                used.signum()<0 || used.compareTo(BigDecimal.valueOf(24))>0)
            throw ApiException.bad("Giờ dự kiến phải lớn hơn 0. Mỗi ngày tối đa 24 giờ và không được ở tương lai.");
        var args=Db.params("id",id,"day",day,"dep",eq.get("departmentId"),"actor",user.id(),"used",used,"planned",planned);
        if(db.scalar("""
            SELECT count(*) FROM equipment_operations e LEFT JOIN equipment_commissioning c ON c.equipment_id=e.id
            WHERE e.id=:id AND e.status='DANG_SU_DUNG'
              AND (c.equipment_id IS NULL OR (c.received_at AT TIME ZONE 'Asia/Ho_Chi_Minh')::date<=:day)
              AND NOT EXISTS (SELECT 1 FROM equipment_transfers t WHERE t.equipment_id=e.id AND t.status='DA_NHAN'
                    AND (t.receipt_at AT TIME ZONE 'Asia/Ho_Chi_Minh')::date>:day)
            """,args)==0) throw ApiException.conflict("Kiểm tra trạng thái máy và ngày bàn giao cho khoa hiện tại.");
        if(db.update("""
            INSERT INTO equipment_usage(equipment_id,department_id,used_on,planned_hours,used_hours,recorded_by)
            VALUES(:id,:dep,:day,:planned,:used,:actor) ON CONFLICT DO NOTHING
            """,args)==0) throw ApiException.conflict("Máy đã ghi nhật ký cho ngày này.");
        domain.event(user,"equipment",id,"USAGE_RECORDED",day.toString());
    }

    public List<Map<String,Object>> performance(CurrentUser user,int days) {
        user.require("EQUIPMENT_READ");
        user.requireOverview();
        if(!Set.of(7,30,90,365).contains(days)) throw ApiException.bad("Kỳ thống kê không hợp lệ.");
        var today=VietnamDate.today();
        // Aggregate independently so two repair attempts and two logs never produce four charges.
        return db.list("""
            WITH costs AS (
                SELECT cost_department_id AS department_id,equipment_id,sum(repair_cost) AS cost,count(*) AS attempts
                FROM repairs WHERE repair_cost IS NOT NULL AND (completed_date AT TIME ZONE 'Asia/Ho_Chi_Minh')::date
                    BETWEEN :start AND :today GROUP BY cost_department_id,equipment_id
            ), logs AS (
                SELECT department_id,equipment_id,sum(planned_hours) AS planned,sum(used_hours) AS used,count(*) AS log_days
                FROM equipment_usage WHERE used_on BETWEEN :start AND :today GROUP BY department_id,equipment_id
            )
            SELECT d.id AS department_id,coalesce(d.name,'Chưa xác định khoa') AS department_name,
                e.code,e.title,c.cost,c.attempts,l.planned,l.used,l.log_days
            FROM costs c FULL JOIN logs l USING(department_id,equipment_id)
            JOIN equipments e ON e.id=coalesce(c.equipment_id,l.equipment_id)
            LEFT JOIN departments d ON d.id=coalesce(c.department_id,l.department_id)
            WHERE %s ORDER BY d.name,e.code
            """.formatted(scope.departmentPredicate(user,"d.id")),Db.params("scopeUser",user.id(),
                "start",today.minusDays(days-1L),"today",today));
    }
}
