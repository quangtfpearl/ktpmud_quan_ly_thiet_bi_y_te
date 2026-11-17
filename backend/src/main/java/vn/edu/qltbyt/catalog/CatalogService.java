package vn.edu.qltbyt.catalog;

import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.qltbyt.common.*;
import vn.edu.qltbyt.identity.CurrentUser;

@Service
public class CatalogService {
    private final Db db;private final DomainSupport domain;
    public CatalogService(Db db,DomainSupport domain){this.db=db;this.domain=domain;}
    // The client chooses a documented resource, never an arbitrary table or field.
    private record Spec(String table,List<String> fields){}
    private Spec spec(String kind){return switch(kind){
        case "categories"->new Spec("equipment_categories",List.of("code","name","description"));
        case "device-types"->new Spec("devices",List.of("code","name","description","category_id"));
        case "units"->new Spec("units",List.of("name","description"));
        case "providers"->new Spec("providers",List.of("code","name","tax_code","address","contact_name","phone","email","is_active"));
        case "projects"->new Spec("projects",List.of("code","name","decision_number","procurement_method","start_date","end_date","status"));
        case "supply-categories"->new Spec("supply_categories",List.of("code","name","unit_id"));
        default->throw ApiException.missing();};}
    public PageResult<Map<String,Object>> list(CurrentUser u,String kind,String q,int page,int size){
        u.require("EQUIPMENT_READ");PageResult.validate(page,size);var spec=spec(kind);
        String w=q==null||q.isBlank()?"":" WHERE position(lower(:q) in lower(name"+(spec.fields.contains("code")?" || ' ' || code":"")+"))>0";
        var p=Db.params("q",q,"limit",size,"offset",(long)page*size);return PageResult.of(db.list("SELECT * FROM "+spec.table+w+" ORDER BY id LIMIT :limit OFFSET :offset",p),page,size,db.scalar("SELECT count(*) FROM "+spec.table+w,p));
    }
    @Transactional public Map<String,Object> save(CurrentUser u,String kind,Long id,Map<String,Object> body){
        u.require("CATALOG_MANAGE");var spec=spec(kind);Input in=new Input(body);var p=new HashMap<String,Object>();
        for(String column:spec.fields){
            String key=camel(column);Object value;
            if(column.endsWith("_id")){Long ref=in.id(key,column.equals("category_id"));domain.reference(column.equals("category_id")?"equipment_categories":"units",ref);value=ref;}
            else if(column.endsWith("_date"))value=in.date(key,false);
            else if(column.equals("is_active"))value=body.containsKey(key)?in.bool(key,true):true;
            else value=in.text(key,column.equals("code")||column.equals("tax_code")||column.equals("status")?50:column.equals("phone")?20:255,column.equals("code")||column.equals("name"));
            p.put(column,value);
        }
        if(p.get("email") instanceof String email&&!email.matches("^[^\\s@]+@[^\\s@]+\\.[^\\s@]+$"))throw ApiException.bad("Email không hợp lệ.");
        if(kind.equals("projects")){Input.dates(in.date("startDate",false),in.date("endDate",false));if(p.get("status")!=null&&!Set.of("DANG_THUC_HIEN","HOAN_THANH","TAM_DUNG").contains(p.get("status")))throw ApiException.bad("Trạng thái dự án không hợp lệ.");}
        if(id==null)id=db.insert("INSERT INTO "+spec.table+"("+String.join(",",spec.fields)+") VALUES("+String.join(",",spec.fields.stream().map(f->":"+f).toList())+") RETURNING id",p);
        else{
            var old=db.one("SELECT * FROM "+spec.table+" WHERE id=:id FOR UPDATE",Db.params("id",id));domain.version(old,in.version());p.put("id",id);
            db.update("UPDATE "+spec.table+" SET "+String.join(",",spec.fields.stream().map(f->f+"=:"+f).toList())+",version=version+1 WHERE id=:id",p);
        }
        if(kind.equals("supply-categories"))db.update("INSERT INTO supplies_inventory(supply_category_id) VALUES(:id) ON CONFLICT(supply_category_id) DO NOTHING",Db.params("id",id));
        domain.event(u,"catalog-"+kind,id,"SAVED",null);return db.one("SELECT * FROM "+spec.table+" WHERE id=:id",Db.params("id",id));
    }
    @Transactional public void categories(CurrentUser u,long provider,Map<String,Object> body){
        u.require("CATALOG_MANAGE");Input in=new Input(body);var ids=in.ids("categoryIds");
        var p=db.one("SELECT * FROM providers WHERE id=:id FOR UPDATE",Db.params("id",provider));domain.version(p,in.version());
        for(long id:ids)domain.reference("equipment_categories",id);
        db.update("DELETE FROM provider_categories WHERE provider_id=:id",Db.params("id",provider));
        for(long id:ids)db.update("INSERT INTO provider_categories(provider_id,category_id) VALUES(:provider,:category)",Db.params("provider",provider,"category",id));
        db.update("UPDATE providers SET version=version+1 WHERE id=:id",Db.params("id",provider));domain.event(u,"catalog-providers",provider,"CATEGORIES_CHANGED",null);
    }
    public List<Map<String,Object>> providerCategories(CurrentUser u,long provider){u.require("EQUIPMENT_READ");return db.list("SELECT c.* FROM equipment_categories c JOIN provider_categories pc ON pc.category_id=c.id WHERE pc.provider_id=:id ORDER BY c.id",Db.params("id",provider));}
    public static String camel(String column){StringBuilder s=new StringBuilder();boolean upper=false;for(char c:column.toCharArray()){if(c=='_')upper=true;else{s.append(upper?Character.toUpperCase(c):c);upper=false;}}return s.toString();}
}
