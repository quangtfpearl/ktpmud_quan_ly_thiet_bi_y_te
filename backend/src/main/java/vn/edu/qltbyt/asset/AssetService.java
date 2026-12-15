package vn.edu.qltbyt.asset;

import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.qltbyt.common.*;
import vn.edu.qltbyt.identity.*;

@Service
public class AssetService {
    private final Db db;private final AccessScope scope;private final DomainSupport domain;
    private static final String RECEIVING_MEMBER="""
        EXISTS (SELECT 1 FROM department_users du WHERE du.department_id=a.to_department_id AND du.user_id=:scopeUser
                AND du.started_on<=CURRENT_DATE AND (du.ended_on IS NULL OR du.ended_on>=CURRENT_DATE))
        """;
    public AssetService(Db db,AccessScope scope,DomainSupport domain){this.db=db;this.scope=scope;this.domain=domain;}

    static boolean isBeforeTransferDate(Instant storedTransferDate, Instant now) {
        // The API's date is stored as UTC midnight, including on existing requests.
        LocalDate transferDate = LocalDate.ofInstant(storedTransferDate, ZoneOffset.UTC);
        LocalDate todayInVietnam = LocalDate.ofInstant(now, VietnamDate.ZONE);
        return todayInVietnam.isBefore(transferDate);
    }

    private String table(String kind){return switch(kind){case "transfers"->"equipment_transfers";case "procurements"->"procurement_requests";case "liquidations"->"liquidations";case "inventories"->"inventories";default->throw ApiException.missing();};}
    private String base(CurrentUser u,String kind){
        if(kind.equals("inventories")){u.require("ASSET_MANAGE");return " FROM inventories a WHERE true";}
        u.require("EQUIPMENT_READ");
        if(kind.equals("transfers")){
            if(u.director())throw ApiException.forbidden();
            String visibility=u.globalRead()?"true":"""
                EXISTS (SELECT 1 FROM department_users du WHERE du.department_id IN (a.from_department_id,a.to_department_id)
                  AND du.user_id=:scopeUser AND du.started_on<=CURRENT_DATE AND (du.ended_on IS NULL OR du.ended_on>=CURRENT_DATE))
                """;
            return " FROM equipment_transfers a JOIN equipments e ON e.id=a.equipment_id WHERE "+visibility;
        }
        if(kind.equals("procurements"))return " FROM procurement_requests a JOIN departments d ON d.id=a.department_id WHERE "+(u.globalRead()?"true":"EXISTS(SELECT 1 FROM department_users du WHERE du.department_id=a.department_id AND du.user_id=:scopeUser AND du.started_on<=CURRENT_DATE AND (du.ended_on IS NULL OR du.ended_on>=CURRENT_DATE))");
        if(kind.equals("liquidations"))u.requireOverview();
        return " FROM "+table(kind)+" a JOIN equipments e ON e.id=a.equipment_id WHERE "+scope.equipmentPredicate(u,"e");
    }
    private String selection(String kind){
        if(kind.equals("transfers"))return "SELECT a.*,e.code AS equipment_code,e.title AS equipment_title,"+RECEIVING_MEMBER+" AS receiving_member";
        if(kind.equals("inventories"))return """
            SELECT a.*, (SELECT count(*) FROM inventory_items i WHERE i.inventory_id=a.id
                AND i.present IS NOT NULL AND (NOT i.present OR i.expected_status IS DISTINCT FROM i.actual_status
                    OR i.expected_department_id IS DISTINCT FROM i.actual_department_id)
                AND NOT EXISTS(SELECT 1 FROM inventory_resolutions ir WHERE ir.item_id=i.id)) AS unresolved
            """;
        return "SELECT a.*,(SELECT display_name FROM users WHERE id=a.appraised_by_user_id) AS appraiser_name"+(kind.equals("procurements")?",d.name AS department_name":kind.equals("inventories")?"":",e.code AS equipment_code,e.title AS equipment_title");
    }
    public PageResult<Map<String,Object>> list(CurrentUser u,String kind,int page,int size){
        table(kind);PageResult.validate(page,size);String base=base(u,kind);var p=Db.params("scopeUser",u.id(),"limit",size,"offset",(long)page*size);
        return PageResult.of(db.list(selection(kind)+base+" ORDER BY a.id DESC LIMIT :limit OFFSET :offset",p),page,size,db.scalar("SELECT count(*)"+base,p));
    }
    public Map<String,Object> get(CurrentUser u,String kind,long id){return db.one(selection(kind)+base(u,kind)+" AND a.id=:id",Db.params("id",id,"scopeUser",u.id()));}
    @Transactional(readOnly=true, isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public Map<String,Object> procurementOverview(CurrentUser user, Long departmentId, int page, int size, boolean noWorking) {
        user.requireOverview();
        PageResult.validate(page, size);
        String pending = base(user, "procurements") + " AND a.status=:pending";
        var args = Db.params("scopeUser", user.id(), "departmentId", departmentId,
                "pending",user.director()?"CHO_DUYET":"CHO_THAM_DINH",
                "limit", size, "offset", (long) page * size);
        var departments = db.list("SELECT d.id, d.name, count(*) AS requests, sum(a.estimated_cost) AS estimated_cost, "
                + "count(*) FILTER (WHERE a.estimated_cost IS NULL) AS missing_cost" + pending
                + " GROUP BY d.id,d.name ORDER BY sum(a.estimated_cost) DESC NULLS LAST,d.name,d.id", args);
        String selected = pending + (departmentId == null ? "" : " AND a.department_id=:departmentId");
        if (noWorking) selected += """
                 AND a.device_id IS NOT NULL AND NOT EXISTS (
                     SELECT 1 FROM equipment_operations e WHERE e.department_id=a.department_id
                       AND e.device_id=a.device_id AND e.status='DANG_SU_DUNG')
                """;
        var tickets = db.list("WITH tickets AS (SELECT a.*, d.name AS department_name " + selected
                + " ORDER BY a.request_date,a.id LIMIT :limit OFFSET :offset) " + """
                SELECT t.*, (SELECT display_name FROM users WHERE id=t.appraised_by_user_id) AS appraiser_name,v.name AS device_name, stock.working, stock.unavailable, stock.suspended
                FROM tickets t LEFT JOIN devices v ON v.id=t.device_id
                LEFT JOIN LATERAL (
                    SELECT count(*) FILTER (WHERE e.status='DANG_SU_DUNG') AS working,
                           count(*) FILTER (WHERE e.status IN ('HONG','BAO_TRI')) AS unavailable,
                           count(*) FILTER (WHERE e.status='TAM_NGUNG') AS suspended
                    FROM equipment_operations e WHERE e.department_id=t.department_id AND e.device_id=t.device_id
                ) stock ON t.device_id IS NOT NULL
                ORDER BY t.request_date, t.id
                """, args);
        return Map.of("departments", departments, "tickets", PageResult.of(tickets, page, size,
                db.scalar("SELECT count(*)" + selected, args)));
    }
    @Transactional public Map<String,Object> create(CurrentUser u,String kind,Map<String,Object> body){
        Input in=new Input(body);String t=table(kind);long id;
        if(kind.equals("procurements")){
            u.require("PROCUREMENT_REQUEST");long dep=in.id("departmentId",true);domain.department(u,dep);
            Long device = in.id("deviceId", false);
            if (device == null && body.get("requestedQuantity") != null)
                throw ApiException.bad("Cần chọn loại thiết bị khi ghi số lượng.");
            Integer quantity = device == null ? null : in.quantity("requestedQuantity", false);
            domain.reference("devices", device);
            id=db.insert("""
                    INSERT INTO procurement_requests(department_id,requested_by_user_id,title,estimated_cost,
                        request_date,status,device_id,requested_quantity)
                    VALUES(:dep,:actor,:title,:cost,CURRENT_DATE,'CHO_THAM_DINH',:device,:quantity) RETURNING id
                    """,Db.params("dep",dep,"actor",u.id(),"title",in.text("title",255,true),
                            "cost",in.money("estimatedCost",true),"device",device,"quantity",quantity));
        }else if(kind.equals("inventories")){
            u.require("ASSET_MANAGE");Long dep=in.id("departmentId",false);domain.reference("departments",dep);LocalDate start=in.date("startDate",true);if(start.isAfter(LocalDate.now()))throw ApiException.bad("Chỉ mở đợt kiểm kê đã đến ngày bắt đầu.");
            id=db.insert("INSERT INTO inventories(title,start_date,department_id,created_by_user_id,status) VALUES(:title,:start,:dep,:actor,'DANG_KIEM_KE') RETURNING id",Db.params("title",in.text("title",255,true),"start",start,"dep",dep,"actor",u.id()));
            int count=db.update("INSERT INTO inventory_items(inventory_id,equipment_id,expected_department_id,expected_status) SELECT :id,id,department_id,status FROM equipment_operations WHERE status<>'DA_THANH_LY'"+(dep==null?"":" AND department_id=:dep"),Db.params("id",id,"dep",dep));
            if(count==0)throw ApiException.bad("Không có thiết bị phù hợp để mở đợt kiểm kê.");
        }else{
            u.require("ASSET_MANAGE");long eq=in.id("equipmentId",true);var e=domain.lockEquipment(u,eq,false);domain.version(e,in.integer("equipmentVersion",true));domain.available(eq);
            String reason=in.text("reason",255,true);
            if(kind.equals("transfers")){
                requireTransferable(eq);
                long dep=in.id("toDepartmentId",true);domain.reference("departments",dep);if(dep==Db.id(e,"departmentId"))throw ApiException.bad("Khoa nhận phải khác khoa hiện tại.");
                LocalDate date=in.date("transferDate",true);
                id=db.insert("INSERT INTO equipment_transfers(equipment_id,from_department_id,to_department_id,transfer_date,reason,status,requested_by_user_id) VALUES(:eq,:from,:to,:date,:reason,'CHO_DUYET',:actor) RETURNING id",Db.params("eq",eq,"from",e.get("departmentId"),"to",dep,"date",date.atStartOfDay().toInstant(ZoneOffset.UTC),"reason",reason,"actor",u.id()));
            }else{
                if(db.scalar("SELECT count(*) FROM equipment_transfers WHERE equipment_id=:eq AND status='CHO_NHAN'",Db.params("eq",eq))>0)
                    throw ApiException.conflict("Thiết bị đang chờ khoa đích tiếp nhận.");
                id=db.insert("INSERT INTO liquidations(equipment_id,liquidation_date,reason,recovered_amount,status,requested_by_user_id) VALUES(:eq,:date,:reason,:amount,'CHO_THAM_DINH',:actor) RETURNING id",Db.params("eq",eq,"date",in.date("liquidationDate",true),"reason",reason,"amount",in.money("recoveredAmount",true),"actor",u.id()));
            }
        }
        domain.event(u,kind,id,"CREATED",null);return get(u,kind,id);
    }
    @Transactional public Map<String,Object> decide(CurrentUser u,String kind,long id,String action,Map<String,Object> body){
        if(kind.equals("inventories"))throw ApiException.missing();
        boolean transfer=kind.equals("transfers");
        boolean appraisal=Set.of("appraise","decline").contains(action);
        boolean cancel=action.equals("cancel");
        if(!appraisal && !cancel && !Set.of("approve","reject").contains(action))throw ApiException.missing();
        if(transfer && appraisal)throw ApiException.missing();
        if(!cancel){
            if(transfer || appraisal){
                u.require("ASSET_MANAGE");
                if(!u.roles().contains("EQUIPMENT_MANAGER"))throw ApiException.forbidden();
            } else if(!u.director())throw ApiException.forbidden();
        }
        Input in=new Input(body);
        var visible=get(u,kind,id);
        Map<String,Object> equipment=null;
        if(!kind.equals("procurements"))equipment=domain.lockEquipment(u,Db.id(visible,"equipmentId"),false);
        var row=db.one("SELECT * FROM "+table(kind)+" WHERE id=:id FOR UPDATE",Db.params("id",id));
        domain.version(row,in.version());
        boolean creator=row.get("requestedByUserId") instanceof Number n && n.longValue()==u.id();
        if(cancel!=creator || (row.get("appraisedByUserId") instanceof Number a && a.longValue()==u.id()))
            throw ApiException.forbidden();
        boolean awaitingAppraisal="CHO_THAM_DINH".equals(row.get("status"));
        boolean awaitingDecision="CHO_DUYET".equals(row.get("status"));
        if(cancel ? !(awaitingAppraisal || awaitingDecision) : appraisal ? !awaitingAppraisal : !awaitingDecision)
            throw ApiException.conflict("Phiếu không còn ở bước xử lý này. Hãy tải lại danh sách.");
        String note=in.text("note",500,!action.equals("approve"));
        if(appraisal){
            boolean pass=action.equals("appraise");
            if(pass && equipment!=null) domain.available(Db.id(equipment,"id"));
            String status=pass?"CHO_DUYET":"TU_CHOI";
            db.update("UPDATE "+table(kind)+" SET status=:status,appraised_by_user_id=:actor,appraised_at=now(),appraisal_note=:note,version=version+1 WHERE id=:id",
                Db.params("status",status,"actor",u.id(),"note",note,"id",id));
            domain.event(u,kind,id,pass?"APPRAISED":"APPRAISAL_DECLINED",note);
            return get(u,kind,id);
        }
        if(action.equals("approve")&&equipment!=null){
            long eq=Db.id(equipment,"id");domain.available(eq);
            if(kind.equals("transfers")){
                requireTransferable(eq);
                if(Db.id(equipment,"departmentId")!=Db.id(row,"fromDepartmentId"))throw ApiException.conflict("Khoa quản lý đã thay đổi. Cần lập phiếu mới.");
                if (isBeforeTransferDate((Instant) row.get("transferDate"), Instant.now())) {
                    throw ApiException.conflict("Chưa đến ngày điều chuyển.");
                }
                if(db.scalar("SELECT count(*) FROM liquidations WHERE equipment_id=:eq AND status IN ('CHO_DUYET','CHO_THAM_DINH')",Db.params("eq",eq))>0)throw ApiException.conflict("Thiết bị đang chờ thanh lý.");
            }else{
                if(((LocalDate)row.get("liquidationDate")).isAfter(VietnamDate.today()))throw ApiException.conflict("Chưa đến ngày thanh lý.");
                if(db.scalar("SELECT count(*) FROM equipment_transfers WHERE equipment_id=:eq AND status IN ('CHO_DUYET','CHO_NHAN')",Db.params("eq",eq))>0)throw ApiException.conflict("Cần kết thúc phiếu điều chuyển trước khi thanh lý.");
                db.update("UPDATE equipments SET status='DA_THANH_LY',present_value=0,version=version+1,updated_at=now() WHERE id=:eq",Db.params("eq",eq));
                db.update("UPDATE equipment_users SET ended_at=now() WHERE equipment_id=:eq AND ended_at IS NULL",Db.params("eq",eq));
            }
        }
        String status=action.equals("approve")?"DA_DUYET":action.equals("reject")?"TU_CHOI":"DA_HUY";
        if(kind.equals("transfers") && action.equals("approve")) status="CHO_NHAN";
        db.update("UPDATE "+table(kind)+" SET status=:status,decided_by_user_id=:actor,decided_at=now(),decision_note=:note,version=version+1 WHERE id=:id",Db.params("status",status,"actor",u.id(),"note",note,"id",id));
        domain.event(u,kind,id,status,note);return get(u,kind,id);
    }
    // Called under the same equipment lock as inspection and corrective action updates.
    private void requireTransferable(long equipment) {
        if (db.scalar("SELECT count(*) FROM equipment_commissioning WHERE equipment_id=:id AND stage<>'DA_NHAN'",
                Db.params("id",equipment))>0) throw ApiException.conflict("Thiết bị chưa hoàn tất bàn giao ban đầu.");
        if (db.scalar("SELECT count(*) FROM equipment_operations WHERE id=:id AND status='TAM_NGUNG'",
                Db.params("id", equipment)) > 0)
            throw ApiException.conflict("Máy tạm ngừng sử dụng. Cần kiểm định lại đạt và đóng việc khắc phục trước khi điều chuyển.");
    }

    @Transactional
    public Map<String,Object> receiveTransfer(CurrentUser user,long id,boolean accept,Map<String,Object> body){
        user.require("ASSET_RECEIVE");
        var visible=get(user,"transfers",id);
        long equipment=Db.id(visible,"equipmentId");
        // The receiving ward only has access to this ticket until physical handover.
        var eq=db.one("SELECT * FROM equipments WHERE id=:eq FOR UPDATE",Db.params("eq",equipment));
        var args=Db.params("id",id,"scopeUser",user.id(),"eq",equipment);
        var ticket=db.one("SELECT a.*,"+RECEIVING_MEMBER+" AS receiving_member FROM equipment_transfers a WHERE a.id=:id FOR UPDATE OF a",args);
        if(!Boolean.TRUE.equals(ticket.get("receivingMember"))) throw ApiException.forbidden();
        var input=new Input(body);
        domain.version(ticket,input.version());
        if(!"CHO_NHAN".equals(ticket.get("status"))) throw ApiException.conflict("Phiếu không còn chờ khoa nhận.");
        String note=input.text("note",500,!accept);
        String status=accept?"DA_NHAN":"TU_CHOI_NHAN";
        if(accept){
            domain.available(equipment);
            requireTransferable(equipment);
            if("DA_THANH_LY".equals(eq.get("status")) || Db.id(eq,"departmentId")!=Db.id(ticket,"fromDepartmentId"))
                throw ApiException.conflict("Thiết bị hoặc khoa quản lý đã thay đổi.");
            args.put("target",ticket.get("toDepartmentId"));
            db.update("UPDATE equipments SET department_id=:target,version=version+1,updated_at=now() WHERE id=:eq",args);
            db.update("UPDATE equipment_users SET ended_at=now() WHERE equipment_id=:eq AND ended_at IS NULL",args);
        }
        args.put("status",status);args.put("note",note);
        db.update("UPDATE equipment_transfers SET status=:status,receipt_at=now(),receipt_actor_id=:scopeUser,receipt_note=:note,version=version+1 WHERE id=:id",args);
        domain.event(user,"transfers",id,status,note);
        return get(user,"transfers",id);
    }
    public PageResult<Map<String,Object>> items(CurrentUser u,long id,int page,int size){
        get(u,"inventories",id);PageResult.validate(page,size);var p=Db.params("id",id,"limit",size,"offset",(long)page*size);
        var result=PageResult.of(db.list("""
            SELECT i.*,e.code AS equipment_code,e.title AS equipment_title,d.name AS expected_department_name,
                   target.name AS actual_department_name,ir.outcome,ir.reference,ir.note AS resolution_note,
                   ir.resolved_at,u.display_name AS resolver,
                   i.present IS NOT NULL AND (NOT i.present OR i.expected_department_id IS DISTINCT FROM i.actual_department_id
                        OR i.expected_status IS DISTINCT FROM i.actual_status) AS discrepancy
            FROM inventory_items i JOIN equipments e ON e.id=i.equipment_id JOIN departments d ON d.id=i.expected_department_id
            LEFT JOIN departments target ON target.id=i.actual_department_id LEFT JOIN inventory_resolutions ir ON ir.item_id=i.id
            LEFT JOIN users u ON u.id=ir.resolved_by WHERE inventory_id=:id ORDER BY i.id LIMIT :limit OFFSET :offset
            """,p),page,size,db.scalar("SELECT count(*) FROM inventory_items WHERE inventory_id=:id",p));
        return result;
    }
    @Transactional
    public void resolve(CurrentUser u,long inventory,long item,Map<String,Object> body) {
        u.require("ASSET_MANAGE");
        var in=new Input(body);
        var args=Db.params("id",inventory,"item",item,"actor",u.id(),
            "outcome",in.choice("outcome","DA_DOI_CHIEU","DA_DIEU_CHUYEN","DA_BAO_HONG","DA_LAP_BIEN_BAN"),
            "reference",in.text("reference",120,true),"note",in.text("note",500,true));
        var batch=db.one("SELECT status FROM inventories WHERE id=:id FOR UPDATE",args);
        if(!"DA_DONG".equals(batch.get("status"))) throw ApiException.conflict("Cần đóng đợt trước khi xử lý chênh lệch.");
        var row=db.one("SELECT * FROM inventory_items WHERE inventory_id=:id AND id=:item FOR UPDATE",args);
        domain.version(row,in.version());
        if (Boolean.TRUE.equals(row.get("present")) && Objects.equals(row.get("actualDepartmentId"),row.get("expectedDepartmentId"))
                && Objects.equals(row.get("actualStatus"),row.get("expectedStatus")))
            throw ApiException.conflict("Dòng kiểm kê không có chênh lệch.");
        if(db.update("""
                INSERT INTO inventory_resolutions(item_id,outcome,reference,note,resolved_by)
                VALUES(:item,:outcome,:reference,:note,:actor) ON CONFLICT DO NOTHING
                """,args)!=1) throw ApiException.conflict("Chênh lệch đã có kết luận.");
        domain.event(u,"inventories",inventory,"RESOLVED","Dòng #"+item+" · "+args.get("reference"));
    }

    @Transactional public void check(CurrentUser u,long inventory,long item,Map<String,Object> body){
        u.require("ASSET_MANAGE");Input in=new Input(body);
        var batch=db.one("SELECT * FROM inventories WHERE id=:id FOR UPDATE",Db.params("id",inventory));if(!"DANG_KIEM_KE".equals(batch.get("status")))throw ApiException.conflict("Đợt kiểm kê đã đóng.");
        var row=db.one("SELECT * FROM inventory_items WHERE id=:item AND inventory_id=:id FOR UPDATE",Db.params("item",item,"id",inventory));domain.version(row,in.version());
        boolean present=in.bool("present",true);Long dep=in.id("actualDepartmentId",present);domain.reference("departments",dep);
        String status=present?in.choice("actualStatus","TAM_NGUNG","CHUA_SU_DUNG","DANG_SU_DUNG","HONG","BAO_TRI","DA_THANH_LY"):null;
        String notes=in.text("notes",500,!present);
        db.update("UPDATE inventory_items SET present=:present,actual_department_id=:dep,actual_status=:status,notes=:notes,checked_by_user_id=:actor,checked_at=now(),version=version+1 WHERE id=:id",Db.params("present",present,"dep",dep,"status",status,"notes",notes,"actor",u.id(),"id",item));
        db.update("UPDATE inventories SET version=version+1 WHERE id=:id",Db.params("id",inventory));domain.event(u,"inventories",inventory,"ITEM_CHECKED","Thiết bị #"+row.get("equipmentId"));
    }
    @Transactional public Map<String,Object> close(CurrentUser u,long id,Map<String,Object> body){
        u.require("ASSET_MANAGE");Input in=new Input(body);var row=db.one("SELECT * FROM inventories WHERE id=:id FOR UPDATE",Db.params("id",id));domain.version(row,in.version());
        if(!"DANG_KIEM_KE".equals(row.get("status")))throw ApiException.conflict("Đợt kiểm kê đã đóng.");
        if(db.scalar("SELECT count(*) FROM inventory_items WHERE inventory_id=:id AND present IS NULL",Db.params("id",id))>0)throw ApiException.conflict("Còn thiết bị chưa kiểm kê. Cần ghi nhận đủ trước khi đóng.");
        db.update("UPDATE inventories SET status='DA_DONG',end_date=CURRENT_DATE,closed_by_user_id=:actor,version=version+1 WHERE id=:id",Db.params("actor",u.id(),"id",id));domain.event(u,"inventories",id,"CLOSED",null);return get(u,"inventories",id);
    }
    public List<Map<String,Object>> events(CurrentUser u,String kind,long id){get(u,kind,id);return db.list("SELECT ev.*,u.display_name AS actor_name FROM operation_events ev JOIN users u ON u.id=ev.actor_id WHERE entity_type=:kind AND entity_id=:id ORDER BY ev.id",Db.params("kind",kind,"id",id));}
}
