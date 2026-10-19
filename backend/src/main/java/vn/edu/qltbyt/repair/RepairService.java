package vn.edu.qltbyt.repair;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.*;
import jakarta.validation.constraints.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.qltbyt.common.*;
import vn.edu.qltbyt.identity.*;

@Service
public class RepairService {
    private final Db db; private final AccessScope scope;
    public RepairService(Db db,AccessScope scope) { this.db=db; this.scope=scope; }
    public record RequestInput(@NotNull @Positive Long equipmentId,@NotBlank @Size(max=500) String issueDescription,@Pattern(regexp="CAO|TRUNG_BINH|THAP") String priority) {}
    public record Completion(@NotNull @PositiveOrZero Long version,@NotNull @PositiveOrZero @Digits(integer=13,fraction=2) BigDecimal repairCost,
        @NotBlank @Size(max=500) String repairDetails,@NotBlank @Pattern(regexp="PHUC_HOI|CHUA_PHUC_HOI") String resultStatus,Instant completedAt) {}
    private static final String READ="""
        SELECT r.*,e.code AS equipment_code,e.title AS equipment_title FROM repair_requests r JOIN equipments e ON e.id=r.equipment_id
        """;
    public PageResult<Map<String,Object>> list(CurrentUser user,String status,int page,int size) {
        user.require("REPAIR_READ"); PageResult.validate(page,size);
        if(status!=null && !Set.of("CHO_XU_LY","DANG_SUA","DA_XU_LY").contains(status)) throw ApiException.bad("Trạng thái yêu cầu không hợp lệ.");
        String where=" WHERE "+scope.equipmentPredicate(user,"e")+(status==null ? "":" AND r.status=:status");
        var p=Db.params("scopeUser",user.id(),"status",status,"limit",size,"offset",(long)page*size);
        return PageResult.of(db.list(READ+where+" ORDER BY r.id DESC LIMIT :limit OFFSET :offset",p),page,size,db.scalar("SELECT count(*) FROM repair_requests r JOIN equipments e ON e.id=r.equipment_id"+where,p));
    }
    public Map<String,Object> get(CurrentUser user,long id) {
        user.require("REPAIR_READ");
        var row=db.one(READ+" WHERE r.id=:id AND "+scope.equipmentPredicate(user,"e"),Db.params("id",id,"scopeUser",user.id()));
        row.put("repairs",db.list("SELECT id,repair_request_id,equipment_id,provider_id,repair_cost,start_date,completed_date,repair_details,performed_by_user_id,result_status FROM repairs WHERE repair_request_id=:id ORDER BY id",Db.params("id",id)));
        return row;
    }
    @Transactional
    public Map<String,Object> create(CurrentUser user,RequestInput input) {
        user.require("REPAIR_REQUEST"); scope.equipment(user,input.equipmentId());
        var equipment=db.one("SELECT status FROM equipments WHERE id=:id FOR UPDATE",Db.params("id",input.equipmentId()));
        if("DA_THANH_LY".equals(equipment.get("status"))) throw ApiException.conflict("Thiết bị đã thanh lý.");
        if(db.scalar("SELECT count(*) FROM repair_requests WHERE equipment_id=:id AND status<>'DA_XU_LY'",Db.params("id",input.equipmentId()))>0) throw ApiException.conflict("Thiết bị đang có yêu cầu chưa xử lý xong.");
        long id=db.insert("""
            INSERT INTO repair_requests(equipment_id,requested_by_user_id,request_date,issue_description,priority,status)
            VALUES(:equipment,:user,now(),:description,:priority,'CHO_XU_LY') RETURNING id
            """,Db.params("equipment",input.equipmentId(),"user",user.id(),"description",input.issueDescription().trim(),"priority",input.priority()==null ? "TRUNG_BINH":input.priority()));
        db.update("UPDATE equipments SET status='HONG',version=version+1,updated_at=now() WHERE id=:id",Db.params("id",input.equipmentId()));
        return get(user,id);
    }
    @Transactional
    public Map<String,Object> accept(CurrentUser user,long id) {
        user.require("REPAIR_PROCESS"); var request=lock(user,id);
        if(!"CHO_XU_LY".equals(request.get("status"))) throw ApiException.conflict("Yêu cầu không còn ở trạng thái chờ xử lý.");
        long equipment=Db.id(request,"equipmentId");
        db.insert("INSERT INTO repairs(repair_request_id,equipment_id,performed_by_user_id,start_date) VALUES(:request,:equipment,:user,now()) RETURNING id",Db.params("request",id,"equipment",equipment,"user",user.id()));
        db.update("UPDATE repair_requests SET status='DANG_SUA',version=version+1 WHERE id=:id",Db.params("id",id));
        db.update("UPDATE equipments SET status='BAO_TRI',version=version+1,updated_at=now() WHERE id=:id",Db.params("id",equipment));
        return get(user,id);
    }
    @Transactional
    public Map<String,Object> complete(CurrentUser user,long id,Completion input) {
        user.require("REPAIR_PROCESS"); var request=lock(user,id);
        if(!"DANG_SUA".equals(request.get("status")) || Db.id(request,"version")!=input.version()) throw ApiException.conflict("Trạng thái hoặc phiên bản yêu cầu đã thay đổi.");
        var repair=db.one("SELECT * FROM repairs WHERE repair_request_id=:id FOR UPDATE",Db.params("id",id));
        if(Db.id(repair,"performedByUserId")!=user.id() && !user.roles().contains("ADMIN")) throw ApiException.forbidden();
        Instant completed=input.completedAt()==null ? Instant.now():input.completedAt();
        if(completed.isBefore((Instant)repair.get("startDate")) || completed.isAfter(Instant.now().plusSeconds(60))) throw ApiException.bad("Thời điểm hoàn thành không hợp lệ.");
        db.update("""
            UPDATE repairs SET repair_cost=:cost,repair_details=:details,completed_date=:completed,result_status=:result WHERE id=:id
            """,Db.params("id",Db.id(repair,"id"),"cost",input.repairCost(),"details",input.repairDetails().trim(),"completed",completed,"result",input.resultStatus()));
        db.update("UPDATE repair_requests SET status='DA_XU_LY',version=version+1 WHERE id=:id",Db.params("id",id));
        db.update("UPDATE equipments SET status=:status,version=version+1,updated_at=now() WHERE id=:id",Db.params("id",Db.id(request,"equipmentId"),"status","PHUC_HOI".equals(input.resultStatus()) ? "DANG_SU_DUNG":"HONG"));
        return get(user,id);
    }
    public Map<String,Object> history(CurrentUser user,long equipment) {
        user.require("REPAIR_READ"); scope.equipment(user,equipment);
        return Map.of("requests",db.list("SELECT * FROM repair_requests WHERE equipment_id=:id ORDER BY id DESC",Db.params("id",equipment)),
            "repairs",db.list("SELECT * FROM repairs WHERE equipment_id=:id ORDER BY id DESC",Db.params("id",equipment)));
    }
    private Map<String,Object> lock(CurrentUser user,long request) {
        var visible=get(user,request); long equipment=Db.id(visible,"equipmentId");
        // Equipment first, request second: same lock order as report/complete, preventing double acceptance.
        db.one("SELECT id FROM equipments WHERE id=:id FOR UPDATE",Db.params("id",equipment));
        return db.one("SELECT * FROM repair_requests WHERE id=:id FOR UPDATE",Db.params("id",request));
    }
}
