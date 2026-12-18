package vn.edu.qltbyt.equipment;

import java.math.BigDecimal;
import java.util.*;
import jakarta.validation.constraints.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.qltbyt.common.*;
import vn.edu.qltbyt.identity.*;

@Service
public class EquipmentService {
    private final Db db; private final AccessScope scope; private final DomainSupport domain;
    public EquipmentService(Db db,AccessScope scope,DomainSupport domain) { this.db=db; this.scope=scope; this.domain=domain; }
    public record EquipmentInput(
        @NotBlank @Size(max=50) String code, @NotBlank @Size(max=255) String title,
        @NotNull @Positive Long departmentId, @NotNull @Positive Long deviceId,
        @Size(max=255) String model, @Size(max=255) String serial, @Size(max=255) String assetType,
        @Size(max=255) String manufacturer, @Size(max=255) String origin, @Size(max=255) String qrCode,
        @PositiveOrZero @Digits(integer=13,fraction=2) BigDecimal importPrice,
        @PositiveOrZero @Digits(integer=13,fraction=2) BigDecimal firstValue,
        @PositiveOrZero @Digits(integer=13,fraction=2) BigDecimal presentValue,
        @Pattern(regexp="LOAI_[ABCD]") String riskLevel,
        @Positive Long unitId, @Positive Long providerId, @Positive Long projectId, @PositiveOrZero Long version) {}
    private static final String READ="""
        SELECT e.*, d.name AS department_name, dv.name AS device_name, c0.stage AS commissioning_stage,
            (SELECT count(*) FROM corrective_actions c WHERE c.equipment_id=e.id AND c.resolved_at IS NULL AND e.status<>'DA_THANH_LY') AS open_corrective_count
        FROM equipment_operations e LEFT JOIN equipment_commissioning c0 ON c0.equipment_id=e.id
        JOIN departments d ON d.id=e.department_id JOIN devices dv ON dv.id=e.device_id
        """;
    public PageResult<Map<String,Object>> list(CurrentUser user,String q,Long departmentId,String status,boolean archived,int page,int size) {
        user.require("EQUIPMENT_READ"); PageResult.validate(page,size);
        if (status!=null && !Set.of("TAM_NGUNG","CHUA_SU_DUNG","DANG_SU_DUNG","HONG","BAO_TRI","DA_THANH_LY").contains(status)) throw ApiException.bad("Trạng thái thiết bị không hợp lệ.");
        if (archived) user.require("EQUIPMENT_WRITE");
        String where=" WHERE "+scope.equipmentPredicate(user,"e")+
            (archived ? " AND e.archived_at IS NOT NULL" : " AND e.archived_at IS NULL");
        var p=Db.params("scopeUser",user.id(),"limit",size,"offset",(long)page*size);
        if(q!=null && !q.isBlank()) { where+=" AND position(lower(:q) in lower(e.code || ' ' || e.title))>0"; p.put("q",q.trim()); }
        if(departmentId!=null) { where+=" AND e.department_id=:department"; p.put("department",departmentId); }
        if(status!=null) { where+=" AND e.status=:status"; p.put("status",status); }
        return PageResult.of(db.list(READ+where+" ORDER BY e.id DESC LIMIT :limit OFFSET :offset",p),page,size,db.scalar("SELECT count(*) FROM equipment_operations e"+where,p));
    }
    public List<Map<String,Object>> statusByDepartment(CurrentUser user) {
        user.require("EQUIPMENT_READ");
        String sql = """
            SELECT d.id AS department_id, d.name AS department_name, v.id AS device_id, v.name AS device_name,
                count(*) FILTER (WHERE e.status='DANG_SU_DUNG') AS in_use,
                count(*) FILTER (WHERE e.status='CHUA_SU_DUNG') AS unused,
                count(*) FILTER (WHERE e.status='HONG') AS broken,
                count(*) FILTER (WHERE e.status='BAO_TRI') AS maintenance,
                count(*) FILTER (WHERE e.status='TAM_NGUNG') AS suspended
            FROM departments d
            LEFT JOIN equipment_operations e ON e.department_id=d.id AND e.archived_at IS NULL AND e.status<>'DA_THANH_LY'
            LEFT JOIN devices v ON v.id=e.device_id
            WHERE %s
            GROUP BY d.id, d.name, v.id, v.name
            ORDER BY d.name, d.id, v.name, v.id
            """.formatted(scope.departmentPredicate(user,"d.id"));
        return db.list(sql, Db.params("scopeUser",user.id()));
    }
    public Map<String,Object> get(CurrentUser user,long id) {
        user.require("EQUIPMENT_READ");
        return db.one(READ+" WHERE e.id=:id AND " + (user.permissions().contains("EQUIPMENT_WRITE")?"":"e.archived_at IS NULL AND ")+scope.equipmentPredicate(user,"e"),Db.params("id",id,"scopeUser",user.id()));
    }
    @Transactional
    public Map<String,Object> create(CurrentUser user,EquipmentInput input) {
        user.require("EQUIPMENT_WRITE"); domain.department(user,input.departmentId()); validateReferences(input);
        long id=db.insert("""
            INSERT INTO equipments(code,title,department_id,device_id,model,serial,asset_type,manufacturer,origin,qr_code,
                import_price,first_value,present_value,risk_level,unit_id,provider_id,project_id,status)
            VALUES(:code,:title,:department,:device,:model,:serial,:asset,:manufacturer,:origin,:qr,:importPrice,:firstValue,:presentValue,:risk,:unit,:provider,:project,'CHUA_SU_DUNG') RETURNING id
            """,parameters(input));
        db.update("INSERT INTO equipment_commissioning(equipment_id,registered_by,stage) VALUES(:id,:actor,'CHO_NGHIEM_THU')",
            Db.params("id",id,"actor",user.id()));
        domain.event(user,"equipment",id,"REGISTERED",null);
        return get(user,id);
    }
    @Transactional
    public Map<String,Object> update(CurrentUser user,long id,EquipmentInput input) {
        user.require("EQUIPMENT_WRITE"); domain.lockEquipment(user,id,false);
        var current=get(user,id);
        if("CHO_BAN_GIAO".equals(current.get("commissioningStage")))
            throw ApiException.conflict("Hồ sơ đã nghiệm thu, đang chờ khoa nhận.");
        if("DA_THANH_LY".equals(current.get("status")))throw ApiException.conflict("Hồ sơ đã thanh lý được giữ nguyên để bảo toàn lịch sử.");
        if(input.version()==null) throw ApiException.bad("Cần gửi version khi cập nhật thiết bị.");
        if(!Objects.equals(current.get("code"),input.code().trim())) throw ApiException.bad("Mã thiết bị không được thay đổi sau khi tạo.");
        if(Db.id(current,"departmentId")!=input.departmentId()) throw ApiException.bad("Không thể đổi khoa trực tiếp trên hồ sơ đã lưu.");
        validateReferences(input); var p=parameters(input); p.put("id",id); p.put("version",input.version());
        int changed=db.update("""
            UPDATE equipments SET title=:title,device_id=:device,model=:model,serial=:serial,asset_type=:asset,
                manufacturer=:manufacturer,origin=:origin,qr_code=:qr,import_price=:importPrice,first_value=:firstValue,
                present_value=:presentValue,risk_level=:risk,unit_id=:unit,provider_id=:provider,project_id=:project,
                updated_at=now(),version=version+1 WHERE id=:id AND version=:version
            """,p);
        if(changed!=1) throw ApiException.conflict("Hồ sơ đã thay đổi. Tải lại trước khi chỉnh sửa.");
        return get(user,id);
    }
    public record ArchiveInput(@NotNull @PositiveOrZero Long version, @NotBlank @Size(max=255) String reason) {}
    public record RestoreInput(@NotNull @PositiveOrZero Long version) {}

    @Transactional
    public void archive(CurrentUser user,long id,ArchiveInput input) {
        user.require("EQUIPMENT_WRITE");
        var eq=domain.lockEquipment(user,id,true);
        domain.version(eq,input.version());
        domain.available(id);
        var args=Db.params("id",id,"actor",user.id(),"reason",input.reason().strip());
        if(db.scalar("SELECT count(*) FROM equipment_commissioning WHERE equipment_id=:id AND stage='CHO_BAN_GIAO'",args)>0)
            throw ApiException.conflict("Máy đang chờ bàn giao. Hãy hoàn tất bàn giao trước khi xóa.");
        if(db.scalar("SELECT count(*) FROM corrective_actions WHERE equipment_id=:id AND resolved_at IS NULL",args)>0)
            throw ApiException.conflict("Máy còn việc khắc phục chưa đóng.");
        db.update("""
            UPDATE equipments SET archived_at=now(),archived_by=:actor,archive_reason=:reason,
                version=version+1,updated_at=now() WHERE id=:id
            """,args);
        db.update("UPDATE equipment_users SET ended_at=now() WHERE equipment_id=:id AND ended_at IS NULL",args);
        domain.event(user,"equipment",id,"ARCHIVED",input.reason().strip());
    }

    @Transactional
    public void restore(CurrentUser user,long id,RestoreInput input) {
        user.require("EQUIPMENT_WRITE");
        user.require("EQUIPMENT_READ");
        var args=Db.params("id",id,"scopeUser",user.id());
        var eq=db.one("SELECT e.version,e.archived_at FROM equipments e WHERE e.id=:id AND "+
            scope.equipmentPredicate(user,"e")+" FOR UPDATE OF e",args);
        domain.version(eq,input.version());
        if(eq.get("archivedAt")==null)throw ApiException.conflict("Máy không nằm trong danh sách đã xóa.");
        db.update("""
            UPDATE equipments SET archived_at=NULL,archived_by=NULL,archive_reason=NULL,
                version=version+1,updated_at=now() WHERE id=:id
            """,args);
        domain.event(user,"equipment",id,"RESTORED",null);
    }

    @Transactional
    public int importRows(CurrentUser user,List<EquipmentInput> rows) {
        user.require("EQUIPMENT_WRITE");
        user.require("EQUIPMENT_READ");
        var codes=new HashSet<String>();
        for(var row:rows) {
            String code=row.code().trim();
            if(!codes.add(code))throw ApiException.bad("Mã máy lặp trong tệp: "+code);
            if(db.scalar("SELECT count(*) FROM equipments WHERE code=:code",Db.params("code",code))>0)
                throw ApiException.conflict("Mã "+code+" đã tồn tại. Kiểm tra cả danh sách đã xóa.");
        }
        for(var row:rows) create(user,row);
        return rows.size();
    }

    public List<Map<String,Object>> assignees(CurrentUser user,long id) {
        scope.equipment(user,id);
        return db.list("SELECT u.id,u.display_name,eu.relation_type FROM equipment_users eu JOIN users u ON u.id=eu.user_id WHERE eu.equipment_id=:id AND eu.ended_at IS NULL ORDER BY u.id",Db.params("id",id));
    }
    @Transactional
    public void assign(CurrentUser user,long id,long target,String relation) {
        user.require("EQUIPMENT_ASSIGN"); scope.equipment(user,id);
        domain.lockEquipment(user,id,false);
        if(!Set.of("NguoiPhuTrachChinh","KTV_VanHanh").contains(relation)) throw ApiException.bad("Loại quan hệ không hợp lệ.");
        if(db.find("SELECT id FROM users WHERE id=:id AND is_active=true",Db.params("id",target)).isEmpty()) throw ApiException.bad("Người được phân công không tồn tại hoặc đã khóa.");
        if(db.scalar("SELECT count(*) FROM equipment_users WHERE equipment_id=:id AND user_id=:user AND ended_at IS NULL",Db.params("id",id,"user",target))>0)throw ApiException.conflict("Người dùng đã được phân công cho thiết bị. Kết thúc phân công cũ trước khi thay đổi.");
        if(relation.equals("NguoiPhuTrachChinh"))db.update("UPDATE equipment_users SET ended_at=now() WHERE equipment_id=:id AND relation_type='NguoiPhuTrachChinh' AND ended_at IS NULL",Db.params("id",id));
        db.update("INSERT INTO equipment_users(equipment_id,user_id,relation_type) VALUES(:equipment,:user,:relation) ON CONFLICT(equipment_id,user_id) DO UPDATE SET relation_type=EXCLUDED.relation_type,ended_at=NULL",Db.params("equipment",id,"user",target,"relation",relation));
        db.update("INSERT INTO operation_events(entity_type,entity_id,action,actor_id,detail) VALUES('equipment',:id,'ASSIGNED',:actor,:detail)",Db.params("id",id,"actor",user.id(),"detail","Người dùng #"+target+": "+relation));
    }
    @Transactional public void unassign(CurrentUser user,long id,long target){user.require("EQUIPMENT_ASSIGN");scope.equipment(user,id);domain.lockEquipment(user,id,false);if(db.update("UPDATE equipment_users SET ended_at=now() WHERE equipment_id=:id AND user_id=:target AND ended_at IS NULL",Db.params("id",id,"target",target))!=1)throw ApiException.missing();db.update("INSERT INTO operation_events(entity_type,entity_id,action,actor_id,detail) VALUES('equipment',:id,'UNASSIGNED',:actor,:detail)",Db.params("id",id,"actor",user.id(),"detail","Người dùng #"+target));}
    private Map<String,Object> parameters(EquipmentInput i) {
        return Db.params("code",i.code().trim(),"title",i.title().trim(),"department",i.departmentId(),"device",i.deviceId(),"model",i.model(),"serial",i.serial(),"asset",i.assetType(),"manufacturer",i.manufacturer(),"origin",i.origin(),"qr",i.qrCode(),"importPrice",i.importPrice(),"firstValue",i.firstValue(),"presentValue",i.presentValue(),"risk",i.riskLevel(),"unit",i.unitId(),"provider",i.providerId(),"project",i.projectId());
    }
    private void validateReferences(EquipmentInput i) {
        // Table names are fixed by server code, never copied from client input.
        reference("departments",i.departmentId()); reference("devices",i.deviceId()); reference("units",i.unitId()); reference("providers",i.providerId()); reference("projects",i.projectId());
    }
    private void reference(String table,Long id) { if(id!=null && db.find("SELECT id FROM "+table+" WHERE id=:id",Db.params("id",id)).isEmpty()) throw ApiException.bad("Danh mục hoặc khoa tham chiếu không tồn tại."); }
}
