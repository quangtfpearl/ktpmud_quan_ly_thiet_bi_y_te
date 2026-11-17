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
    public AssetService(Db db,AccessScope scope,DomainSupport domain){this.db=db;this.scope=scope;this.domain=domain;}
    private String table(String kind){return switch(kind){case "transfers"->"equipment_transfers";case "procurements"->"procurement_requests";case "liquidations"->"liquidations";case "inventories"->"inventories";default->throw ApiException.missing();};}
    private String base(CurrentUser u,String kind){
        if(kind.equals("inventories")){u.require("ASSET_MANAGE");return " FROM inventories a WHERE true";}
        u.require("EQUIPMENT_READ");
        if(kind.equals("procurements"))return " FROM procurement_requests a JOIN departments d ON d.id=a.department_id WHERE "+(u.globalRead()?"true":"EXISTS(SELECT 1 FROM department_users du WHERE du.department_id=a.department_id AND du.user_id=:scopeUser AND du.started_on<=CURRENT_DATE AND (du.ended_on IS NULL OR du.ended_on>=CURRENT_DATE))");
        return " FROM "+table(kind)+" a JOIN equipments e ON e.id=a.equipment_id WHERE "+scope.equipmentPredicate(u,"e");
    }
    private String selection(String kind){return "SELECT a.*"+(kind.equals("procurements")?",d.name AS department_name":kind.equals("inventories")?"":",e.code AS equipment_code,e.title AS equipment_title");}
    public PageResult<Map<String,Object>> list(CurrentUser u,String kind,int page,int size){
        table(kind);PageResult.validate(page,size);String base=base(u,kind);var p=Db.params("scopeUser",u.id(),"limit",size,"offset",(long)page*size);
        return PageResult.of(db.list(selection(kind)+base+" ORDER BY a.id DESC LIMIT :limit OFFSET :offset",p),page,size,db.scalar("SELECT count(*)"+base,p));
    }
    public Map<String,Object> get(CurrentUser u,String kind,long id){return db.one(selection(kind)+base(u,kind)+" AND a.id=:id",Db.params("id",id,"scopeUser",u.id()));}
    @Transactional public Map<String,Object> create(CurrentUser u,String kind,Map<String,Object> body){
        Input in=new Input(body);String t=table(kind);long id;
        if(kind.equals("procurements")){
            u.require("PROCUREMENT_REQUEST");long dep=in.id("departmentId",true);domain.department(u,dep);
            id=db.insert("INSERT INTO procurement_requests(department_id,requested_by_user_id,title,estimated_cost,request_date,status) VALUES(:dep,:actor,:title,:cost,CURRENT_DATE,'CHO_DUYET') RETURNING id",Db.params("dep",dep,"actor",u.id(),"title",in.text("title",255,true),"cost",in.money("estimatedCost",true)));
        }else if(kind.equals("inventories")){
            u.require("ASSET_MANAGE");Long dep=in.id("departmentId",false);domain.reference("departments",dep);LocalDate start=in.date("startDate",true);if(start.isAfter(LocalDate.now()))throw ApiException.bad("Chỉ mở đợt kiểm kê đã đến ngày bắt đầu.");
            id=db.insert("INSERT INTO inventories(title,start_date,department_id,created_by_user_id,status) VALUES(:title,:start,:dep,:actor,'DANG_KIEM_KE') RETURNING id",Db.params("title",in.text("title",255,true),"start",start,"dep",dep,"actor",u.id()));
            int count=db.update("INSERT INTO inventory_items(inventory_id,equipment_id,expected_department_id,expected_status) SELECT :id,id,department_id,status FROM equipments WHERE status<>'DA_THANH_LY'"+(dep==null?"":" AND department_id=:dep"),Db.params("id",id,"dep",dep));
            if(count==0)throw ApiException.bad("Không có thiết bị phù hợp để mở đợt kiểm kê.");
        }else{
            u.require("ASSET_MANAGE");long eq=in.id("equipmentId",true);var e=domain.lockEquipment(u,eq,false);domain.version(e,in.integer("equipmentVersion",true));domain.available(eq);
            String reason=in.text("reason",255,true);
            if(kind.equals("transfers")){
                long dep=in.id("toDepartmentId",true);domain.reference("departments",dep);if(dep==Db.id(e,"departmentId"))throw ApiException.bad("Khoa nhận phải khác khoa hiện tại.");
                LocalDate date=in.date("transferDate",true);
                id=db.insert("INSERT INTO equipment_transfers(equipment_id,from_department_id,to_department_id,transfer_date,reason,status,requested_by_user_id) VALUES(:eq,:from,:to,:date,:reason,'CHO_DUYET',:actor) RETURNING id",Db.params("eq",eq,"from",e.get("departmentId"),"to",dep,"date",date.atStartOfDay().toInstant(ZoneOffset.UTC),"reason",reason,"actor",u.id()));
            }else{
                id=db.insert("INSERT INTO liquidations(equipment_id,liquidation_date,reason,recovered_amount,status,requested_by_user_id) VALUES(:eq,:date,:reason,:amount,'CHO_DUYET',:actor) RETURNING id",Db.params("eq",eq,"date",in.date("liquidationDate",true),"reason",reason,"amount",in.money("recoveredAmount",true),"actor",u.id()));
            }
        }
        domain.event(u,kind,id,"CREATED",null);return get(u,kind,id);
    }
    @Transactional public Map<String,Object> decide(CurrentUser u,String kind,long id,String action,Map<String,Object> body){
        if(kind.equals("inventories"))throw ApiException.missing();
        if(!Set.of("approve","reject","cancel").contains(action))throw ApiException.missing();
        if(!action.equals("cancel"))u.require("ASSET_MANAGE");
        Input in=new Input(body);var visible=get(u,kind,id);Map<String,Object> equipment=null;
        if(!kind.equals("procurements"))equipment=domain.lockEquipment(u,Db.id(visible,"equipmentId"),false);
        var row=db.one("SELECT * FROM "+table(kind)+" WHERE id=:id FOR UPDATE",Db.params("id",id));domain.version(row,in.version());
        if(!"CHO_DUYET".equals(row.get("status")))throw ApiException.conflict("Phiếu không còn chờ duyệt.");
        if(action.equals("cancel")&&Db.id(row,"requestedByUserId")!=u.id()&&!u.roles().contains("ADMIN"))throw ApiException.forbidden();
        if(action.equals("approve")&&Db.id(row,"requestedByUserId")==u.id()&&!u.roles().contains("ADMIN"))throw ApiException.forbidden();
        String note=in.text("note",500,!action.equals("approve"));
        if(action.equals("approve")&&equipment!=null){
            long eq=Db.id(equipment,"id");domain.available(eq);
            if(kind.equals("transfers")){
                if(Db.id(equipment,"departmentId")!=Db.id(row,"fromDepartmentId"))throw ApiException.conflict("Khoa quản lý đã thay đổi. Cần lập phiếu mới.");
                if(((Instant)row.get("transferDate")).isAfter(Instant.now()))throw ApiException.conflict("Chưa đến ngày điều chuyển.");
                if(db.scalar("SELECT count(*) FROM liquidations WHERE equipment_id=:eq AND status='CHO_DUYET'",Db.params("eq",eq))>0)throw ApiException.conflict("Thiết bị đang chờ thanh lý.");
                db.update("UPDATE equipments SET department_id=:dep,version=version+1,updated_at=now() WHERE id=:eq",Db.params("dep",row.get("toDepartmentId"),"eq",eq));
            }else{
                if(((LocalDate)row.get("liquidationDate")).isAfter(LocalDate.now()))throw ApiException.conflict("Chưa đến ngày thanh lý.");
                if(db.scalar("SELECT count(*) FROM equipment_transfers WHERE equipment_id=:eq AND status='CHO_DUYET'",Db.params("eq",eq))>0)throw ApiException.conflict("Cần kết thúc phiếu điều chuyển trước khi thanh lý.");
                db.update("UPDATE equipments SET status='DA_THANH_LY',present_value=0,version=version+1,updated_at=now() WHERE id=:eq",Db.params("eq",eq));
            }
            db.update("UPDATE equipment_users SET ended_at=now() WHERE equipment_id=:eq AND ended_at IS NULL",Db.params("eq",eq));
        }
        String status=action.equals("approve")?"DA_DUYET":action.equals("reject")?"TU_CHOI":"DA_HUY";
        db.update("UPDATE "+table(kind)+" SET status=:status,decided_by_user_id=:actor,decided_at=now(),decision_note=:note,version=version+1 WHERE id=:id",Db.params("status",status,"actor",u.id(),"note",note,"id",id));
        domain.event(u,kind,id,status,note);return get(u,kind,id);
    }
    public PageResult<Map<String,Object>> items(CurrentUser u,long id,int page,int size){
        get(u,"inventories",id);PageResult.validate(page,size);var p=Db.params("id",id,"limit",size,"offset",(long)page*size);
        var result=PageResult.of(db.list("SELECT i.*,e.code AS equipment_code,e.title AS equipment_title,d.name AS expected_department_name FROM inventory_items i JOIN equipments e ON e.id=i.equipment_id JOIN departments d ON d.id=i.expected_department_id WHERE inventory_id=:id ORDER BY i.id LIMIT :limit OFFSET :offset",p),page,size,db.scalar("SELECT count(*) FROM inventory_items WHERE inventory_id=:id",p));
        return result;
    }
    @Transactional public void check(CurrentUser u,long inventory,long item,Map<String,Object> body){
        u.require("ASSET_MANAGE");Input in=new Input(body);
        var batch=db.one("SELECT * FROM inventories WHERE id=:id FOR UPDATE",Db.params("id",inventory));if(!"DANG_KIEM_KE".equals(batch.get("status")))throw ApiException.conflict("Đợt kiểm kê đã đóng.");
        var row=db.one("SELECT * FROM inventory_items WHERE id=:item AND inventory_id=:id FOR UPDATE",Db.params("item",item,"id",inventory));domain.version(row,in.version());
        boolean present=in.bool("present",true);Long dep=in.id("actualDepartmentId",present);domain.reference("departments",dep);
        String status=present?in.choice("actualStatus","CHUA_SU_DUNG","DANG_SU_DUNG","HONG","BAO_TRI","DA_THANH_LY"):null;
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
