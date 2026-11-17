package vn.edu.qltbyt.stock;

import java.util.*;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.qltbyt.common.*;
import vn.edu.qltbyt.identity.*;

@Service
public class StockService {
    private final Db db;private final DomainSupport domain;
    public StockService(Db db,DomainSupport domain){this.db=db;this.domain=domain;}
    public PageResult<Map<String,Object>> list(CurrentUser u,String kind,int page,int size){
        u.require("STOCK_READ");PageResult.validate(page,size);String select,base;
        switch(kind){
            case "balances"->{select="SELECT s.*,c.code,c.name,(s.quantity_in_stock<=s.min_required_quantity) AS low_stock";base=" FROM supplies_inventory s JOIN supply_categories c ON c.id=s.supply_category_id";}
            case "movements"->{select="SELECT s.*,c.name,c.code,u.display_name AS actor_name";base=" FROM stock_movements s JOIN supply_categories c ON c.id=s.supply_category_id LEFT JOIN users u ON u.id=s.performed_by_user_id";}
            case "allocations"->{select="SELECT s.*,c.name,c.code,d.name AS department_name,e.code AS equipment_code";base=" FROM supply_allocations s JOIN supply_categories c ON c.id=s.supply_category_id LEFT JOIN departments d ON d.id=s.department_id LEFT JOIN equipments e ON e.id=s.equipment_id";}
            default->throw ApiException.missing();
        }
        var p=Db.params("limit",size,"offset",(long)page*size);return PageResult.of(db.list(select+base+" ORDER BY s.id DESC LIMIT :limit OFFSET :offset",p),page,size,db.scalar("SELECT count(*)"+base,p));
    }
    @Transactional public Map<String,Object> threshold(CurrentUser u,long category,Map<String,Object> body){
        u.require("STOCK_MANAGE");Input in=new Input(body);domain.reference("supply_categories",category);
        db.update("INSERT INTO supplies_inventory(supply_category_id) VALUES(:id) ON CONFLICT(supply_category_id) DO NOTHING",Db.params("id",category));
        var row=db.one("SELECT * FROM supplies_inventory WHERE supply_category_id=:id FOR UPDATE",Db.params("id",category));domain.version(row,in.version());
        db.update("UPDATE supplies_inventory SET min_required_quantity=:quantity,version=version+1 WHERE supply_category_id=:id",Db.params("id",category,"quantity",in.quantity("minRequiredQuantity",true)));
        domain.event(u,"stock",category,"THRESHOLD_CHANGED",null);return db.one("SELECT * FROM supplies_inventory WHERE supply_category_id=:id",Db.params("id",category));
    }
    @Transactional public Map<String,Object> move(CurrentUser u,String kind,Map<String,Object> body){
        u.require("STOCK_MANAGE");if(!Set.of("receipt","allocate").contains(kind))throw ApiException.missing();Input in=new Input(body);
        long category=in.id("supplyCategoryId",true);int quantity=in.quantity("quantity",false);String key=in.text("requestKey",80,true),reference=in.text("reference",255,true);
        Long provider=in.id("providerId",false),department=in.id("departmentId",false),equipment=in.id("equipmentId",false);
        if(kind.equals("receipt")&&(department!=null||equipment!=null))throw ApiException.bad("Phiếu nhập không nhận đích cấp phát.");
        if(kind.equals("allocate")&&((department==null)==(equipment==null)||provider!=null))throw ApiException.bad("Cấp phát cho đúng một khoa hoặc một thiết bị, không nhập nhà cung cấp.");
        Map<String,Object> target=equipment==null?null:domain.lockEquipment(u,equipment,true); // equipment before stock; an exact retry may refer to an asset retired since then
        domain.reference("supply_categories",category);domain.reference("providers",provider);domain.reference("departments",department);
        db.update("INSERT INTO supplies_inventory(supply_category_id) VALUES(:id) ON CONFLICT(supply_category_id) DO NOTHING",Db.params("id",category));
        var stock=db.one("SELECT * FROM supplies_inventory WHERE supply_category_id=:id FOR UPDATE",Db.params("id",category));
        var previous=db.find("SELECT m.*,a.department_id,a.equipment_id FROM stock_movements m LEFT JOIN supply_allocations a ON a.id=m.allocation_id WHERE request_key=:key",Db.params("key",key));
        String type=kind.equals("receipt")?"RECEIPT":"ALLOCATION";
        if(previous.isPresent()){
            var r=previous.get();
            if(Db.id(r,"supplyCategoryId")!=category||Db.id(r,"quantity")!=quantity||Db.id(r,"performedByUserId")!=u.id()||!type.equals(r.get("kind"))||!reference.equals(r.get("reference"))||!same(provider,r.get("providerId"))||!same(department,r.get("departmentId"))||!same(equipment,r.get("equipmentId")))throw ApiException.conflict("Mã giao dịch đã dùng cho nội dung khác.");
            return r;
        }
        if(target!=null&&"DA_THANH_LY".equals(target.get("status")))throw ApiException.conflict("Không cấp phát mới cho thiết bị đã thanh lý.");
        long current=Db.id(stock,"quantityInStock"),next=kind.equals("receipt")?current+quantity:current-quantity;
        if(next<0)throw ApiException.conflict("Tồn kho không đủ để cấp phát.");if(next>Integer.MAX_VALUE)throw ApiException.bad("Tồn kho vượt giới hạn.");
        Long allocation=null;
        if(kind.equals("allocate"))allocation=db.insert("INSERT INTO supply_allocations(supply_category_id,department_id,equipment_id,allocated_quantity,allocated_date,allocated_by_user_id) VALUES(:category,:dep,:eq,:quantity,now(),:actor) RETURNING id",Db.params("category",category,"dep",department,"eq",equipment,"quantity",quantity,"actor",u.id()));
        db.update("UPDATE supplies_inventory SET quantity_in_stock=:next,version=version+1 WHERE supply_category_id=:category",Db.params("next",next,"category",category));
        long id=db.insert("INSERT INTO stock_movements(supply_category_id,kind,quantity,balance_after,provider_id,allocation_id,reference,request_key,performed_by_user_id) VALUES(:category,:kind,:quantity,:balance,:provider,:allocation,:reference,:key,:actor) RETURNING id",Db.params("category",category,"kind",type,"quantity",quantity,"balance",next,"provider",provider,"allocation",allocation,"reference",reference,"key",key,"actor",u.id()));
        return db.one("SELECT * FROM stock_movements WHERE id=:id",Db.params("id",id));
    }
    private boolean same(Long expected,Object actual){return expected==null?actual==null:actual instanceof Number n&&expected.longValue()==n.longValue();}
}
