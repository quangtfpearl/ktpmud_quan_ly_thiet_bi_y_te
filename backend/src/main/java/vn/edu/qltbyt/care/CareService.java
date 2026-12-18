package vn.edu.qltbyt.care;

import java.time.*;
import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.qltbyt.common.*;
import vn.edu.qltbyt.identity.*;

@Service
public class CareService {
    private final Db db; private final AccessScope scope; private final DomainSupport domain;
    public CareService(Db db,AccessScope scope,DomainSupport domain){this.db=db;this.scope=scope;this.domain=domain;}
    private String table(String kind){return switch(kind){case "warranties"->"warranties";case "maintenances"->"maintenances";case "inspections"->"equipment_inspections";default->throw ApiException.missing();};}
    public PageResult<Map<String,Object>> list(CurrentUser u,String kind,Long equipment,int page,int size){
        u.require("EQUIPMENT_READ");PageResult.validate(page,size);String t=table(kind);
        String w=" WHERE e.archived_at IS NULL AND "+scope.equipmentPredicate(u,"e")+(equipment==null?"":" AND e.id=:equipment");
        var p=Db.params("scopeUser",u.id(),"equipment",equipment,"limit",size,"offset",(long)page*size);
        String base=" FROM "+t+" c JOIN equipments e ON e.id=c.equipment_id";
        return PageResult.of(db.list("SELECT c.*,e.code AS equipment_code,e.title AS equipment_title"+base+w+" ORDER BY c.id DESC LIMIT :limit OFFSET :offset",p),page,size,db.scalar("SELECT count(*)"+base+w,p));
    }
    @Transactional public Map<String,Object> save(CurrentUser u,String kind,Long id,Map<String,Object> body){
        u.require("CARE_WRITE");String t=table(kind);Input in=new Input(body);long equipment=in.id("equipmentId",true);
        domain.lockEquipment(u,equipment,false);
        if(id!=null){var old=db.one("SELECT * FROM "+t+" WHERE id=:id AND equipment_id=:eq FOR UPDATE",Db.params("id",id,"eq",equipment));domain.version(old,in.version());
            if(kind.equals("inspections"))throw ApiException.bad("Kết quả kiểm định được lưu nối tiếp, không sửa lịch sử.");}
        var p=Db.params("equipment",equipment);String columns,values,changes;
        if(kind.equals("warranties")){
            var start=in.date("startDate",true);var end=in.date("endDate",true);Input.dates(start,end);Long provider=in.id("providerId",false);domain.reference("providers",provider);
            p.putAll(Db.params("start",start,"end",end,"provider",provider,"terms",in.text("warrantyTerms",255,false)));
            columns="equipment_id,provider_id,start_date,end_date,warranty_terms";values=":equipment,:provider,:start,:end,:terms";changes="provider_id=:provider,start_date=:start,end_date=:end,warranty_terms=:terms";
        }else if(kind.equals("maintenances")){
            Long frequency=in.integer("frequencyMonths",false);if(frequency!=null&&(frequency<1||frequency>120))throw ApiException.bad("Chu kỳ bảo trì từ 1 đến 120 tháng.");
            Long provider=in.id("providerId",false);domain.reference("providers",provider);
            if(id!=null&&db.scalar("SELECT count(*) FROM maintenance_logs WHERE maintenance_id=:id AND (performed_date AT TIME ZONE 'UTC')::date<:start",Db.params("id",id,"start",in.date("startDate",true)))>0)throw ApiException.bad("Ngày bắt đầu không được sau những lần bảo trì đã ghi nhận.");
            p.putAll(Db.params("start",in.date("startDate",true),"provider",provider,"title",in.text("title",255,true),"frequency",frequency));
            columns="equipment_id,provider_id,title,start_date,frequency_months";values=":equipment,:provider,:title,:start,:frequency";changes="provider_id=:provider,title=:title,start_date=:start,frequency_months=:frequency";
        }else{
            var start=in.date("inspectionDate",true);var end=in.date("nextInspectionDate",true);Input.dates(start,end);if(start.isAfter(VietnamDate.today()))throw ApiException.bad("Ngày thực hiện kiểm định không được ở tương lai.");
            p.putAll(Db.params("start",start,"end",end,"body",in.text("inspectionBody",255,true),"certificate",in.text("certificateNumber",100,true),"result",in.choice("result","DAT","KHONG_DAT")));
            columns="equipment_id,inspection_date,next_inspection_date,inspection_body,certificate_number,result";values=":equipment,:start,:end,:body,:certificate,:result";changes="";
        }
        if(id==null)id=db.insert("INSERT INTO "+t+"("+columns+") VALUES("+values+") RETURNING id",p);
        else {p.put("id",id);db.update("UPDATE "+t+" SET "+changes+",version=version+1 WHERE id=:id",p);}
        if(kind.equals("inspections") && "KHONG_DAT".equals(p.get("result"))) {
            db.update("INSERT INTO corrective_actions(equipment_id,inspection_id,opened_on,reason) VALUES(:eq,:id,:date,:reason)",
                Db.params("eq",equipment,"id",id,"date",p.get("start"),"reason","Kiểm định không đạt · "+p.get("certificate")));
        }
        domain.event(u,kind,id,"SAVED",null);return db.one("SELECT * FROM "+t+" WHERE id=:id",Db.params("id",id));
    }
    @Transactional public Map<String,Object> log(CurrentUser u,long id,Map<String,Object> body){
        u.require("CARE_WRITE");Input in=new Input(body);
        var visible=db.one("SELECT m.* FROM maintenances m JOIN equipments e ON e.id=m.equipment_id WHERE m.id=:id AND "+scope.equipmentPredicate(u,"e"),Db.params("id",id,"scopeUser",u.id()));
        long eq=Db.id(visible,"equipmentId");domain.lockEquipment(u,eq,false);
        var plan=db.one("SELECT * FROM maintenances WHERE id=:id FOR UPDATE",Db.params("id",id));domain.version(plan,in.version());
        LocalDate date=in.date("performedDate",true);if(date.isAfter(VietnamDate.today())||date.isBefore((LocalDate)plan.get("startDate")))throw ApiException.bad("Ngày bảo trì phải từ ngày bắt đầu kế hoạch đến hôm nay.");
        String result=in.choice("resultStatus","DAT","KHONG_DAT");
        String notes=in.text("notes",500,true);
        long log=db.insert("INSERT INTO maintenance_logs(maintenance_id,performed_by_user_id,performed_date,result_status,notes) VALUES(:id,:actor,:date,:result,:notes) RETURNING id",Db.params("id",id,"actor",u.id(),"date",date.atStartOfDay().toInstant(ZoneOffset.UTC),"result",result,"notes",notes));
        db.update("UPDATE maintenances SET version=version+1 WHERE id=:id",Db.params("id",id));domain.event(u,"maintenances",id,"PERFORMED",null);
        if("KHONG_DAT".equals(result)) {
            db.update("INSERT INTO corrective_actions(equipment_id,maintenance_log_id,opened_on,reason) VALUES(:eq,:log,:date,:reason)",
                Db.params("eq",eq,"log",log,"date",date,"reason",notes));
        }
        return db.one("SELECT * FROM maintenance_logs WHERE id=:id",Db.params("id",log));
    }
    public PageResult<Map<String,Object>> logs(CurrentUser u,Long equipment,int page,int size){
        u.require("EQUIPMENT_READ");PageResult.validate(page,size);String base=" FROM maintenance_logs l JOIN maintenances m ON m.id=l.maintenance_id JOIN equipments e ON e.id=m.equipment_id WHERE "+scope.equipmentPredicate(u,"e")+(equipment==null?"":" AND e.id=:equipment");
        var p=Db.params("scopeUser",u.id(),"equipment",equipment,"limit",size,"offset",(long)page*size);
        return PageResult.of(db.list("SELECT l.*,m.title,e.code AS equipment_code"+base+" ORDER BY l.id DESC LIMIT :limit OFFSET :offset",p),page,size,db.scalar("SELECT count(*)"+base,p));
    }
    private record Schedule(String sql, Map<String,Object> params) {}
    private static final String ORDER = " ORDER BY due_date,equipment_id,kind,id";

    public List<Map<String,Object>> due(CurrentUser u) {
        var query=schedule(u,null,"all");
        return db.list(query.sql()+ORDER,query.params());
    }

    @Transactional(readOnly=true, isolation=org.springframework.transaction.annotation.Isolation.REPEATABLE_READ)
    public PageResult<Map<String,Object>> due(CurrentUser u, String kind, String period, int page, int size) {
        var query=schedule(u,kind,period);
        PageResult.validate(page,size);
        var params=query.params();
        long total=db.scalar("SELECT count(*) FROM ("+query.sql()+") matches",params);
        params.put("limit",size);
        params.put("offset",(long)page*size);
        var items=db.list(query.sql()+ORDER+" LIMIT :limit OFFSET :offset",params);
        return PageResult.of(items,page,size,total);
    }

    private Schedule schedule(CurrentUser u,String kind,String period) {
        u.require("EQUIPMENT_READ");
        String scoped=scope.equipmentPredicate(u,"e");
        if(kind!=null && !Set.of("KIEM_DINH","BAO_TRI","BAO_HANH").contains(kind))
            throw ApiException.bad("Loại lịch không hợp lệ.");
        LocalDate today=VietnamDate.today();
        String window=switch(period) {
            case "overdue" -> "due_date < :today";
            case "today" -> "due_date = :today";
            case "next7", "next30" -> "due_date > :today AND due_date <= :until";
            case "all" -> "due_date <= :until";
            default -> throw ApiException.bad("Khoảng thời gian không hợp lệ.");
        };
        var params=Db.params("scopeUser", u.id(), "kind", kind, "today", today,
                "until", today.plusDays(period.equals("next7") ? 7 : 30));
        String sql="""
            SELECT *, CASE WHEN due_date < :today THEN 'QUA_HAN' WHEN due_date = :today THEN 'HOM_NAY' ELSE 'SAP_DEN' END AS timing FROM (
              SELECT 'BAO_HANH' AS kind,w.id,e.id AS equipment_id,e.code AS equipment_code,e.title,w.end_date AS due_date
              FROM warranties w JOIN equipments e ON e.id=w.equipment_id WHERE %s AND e.archived_at IS NULL AND e.status<>'DA_THANH_LY'
              UNION ALL
              SELECT 'KIEM_DINH',i.id,e.id,e.code,e.title,i.next_inspection_date
              FROM equipment_inspections i JOIN equipments e ON e.id=i.equipment_id
              WHERE %s AND e.archived_at IS NULL AND e.status<>'DA_THANH_LY' AND NOT EXISTS(SELECT 1 FROM equipment_inspections newer WHERE newer.equipment_id=i.equipment_id AND (newer.inspection_date,newer.id)>(i.inspection_date,i.id))
              UNION ALL
              SELECT 'BAO_TRI',m.id,e.id,e.code,e.title,
                CASE WHEN l.last_date IS NULL THEN m.start_date WHEN m.frequency_months IS NOT NULL THEN (l.last_date+make_interval(months=>m.frequency_months))::date END
              FROM maintenances m JOIN equipments e ON e.id=m.equipment_id
              LEFT JOIN LATERAL(SELECT (max(performed_date) AT TIME ZONE 'UTC')::date AS last_date FROM maintenance_logs WHERE maintenance_id=m.id) l ON true
              WHERE %s AND e.archived_at IS NULL AND e.status<>'DA_THANH_LY'
            ) schedules WHERE
            """.formatted(scoped,scoped,scoped) + window + (kind==null ? "" : " AND kind=:kind");
        return new Schedule(sql,params);
    }
}
