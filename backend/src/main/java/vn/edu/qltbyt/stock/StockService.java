package vn.edu.qltbyt.stock;

import java.util.*;
import java.time.LocalDate;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import vn.edu.qltbyt.common.*;
import vn.edu.qltbyt.identity.*;

@Service
public class StockService {
    private final Db db;private final DomainSupport domain;
    public StockService(Db db,DomainSupport domain){this.db=db;this.domain=domain;}
    public PageResult<Map<String,Object>> list(CurrentUser u,String kind,String q,int page,int size){
        u.require("STOCK_READ");PageResult.validate(page,size);String select,base;
        switch(kind){
            case "lots"->{select="""
                    SELECT s.*,c.code,c.name,actor.display_name AS recalled_by_name,
                    CASE WHEN s.recalled_at IS NULL THEN 'BINH_THUONG'
                         WHEN EXISTS(SELECT 1 FROM stock_movement_lots x JOIN stock_movements m ON m.id=x.movement_id
                            LEFT JOIN stock_recall_responses rr ON rr.movement_lot_id=x.id
                            WHERE x.lot_id=s.id AND m.kind='ALLOCATION' AND rr.movement_lot_id IS NULL) THEN 'DANG_THU_HOI'
                         ELSE 'DA_CACH_LY' END AS recall_status,
                    """+"(s.expiry_date<(now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date) AS expired";base=" FROM stock_lots s JOIN supply_categories c ON c.id=s.supply_category_id LEFT JOIN users actor ON actor.id=s.recalled_by";}
            case "lot-trace"->{
                select="SELECT s.id,l.recalled_at,rr.returned,rr.not_returned,rr.note,rr.recorded_at,recorder.display_name AS recorder,c.name,l.lot_number,l.expiry_date,m.kind,s.quantity,d.name AS department_name,e.code AS equipment_code,m.reference,m.occurred_at";
                base=" FROM stock_movement_lots s JOIN stock_lots l ON l.id=s.lot_id JOIN supply_categories c ON c.id=l.supply_category_id JOIN stock_movements m ON m.id=s.movement_id LEFT JOIN supply_allocations a ON a.id=m.allocation_id LEFT JOIN departments d ON d.id=a.department_id LEFT JOIN equipments e ON e.id=a.equipment_id LEFT JOIN stock_recall_responses rr ON rr.movement_lot_id=s.id LEFT JOIN users recorder ON recorder.id=rr.recorded_by";
            }
            case "balances"->{
                String available="s.quantity_in_stock-coalesce(l.excluded_quantity,0)";
                select="SELECT s.*,c.code,c.name,"+available+" AS available_quantity,("+available+"<=s.min_required_quantity) AS low_stock";
                base="""
                     FROM supplies_inventory s JOIN supply_categories c ON c.id=s.supply_category_id
                     LEFT JOIN (SELECT supply_category_id,sum(remaining) AS excluded_quantity FROM stock_lots
                         WHERE recalled_at IS NOT NULL OR expiry_date<(now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date GROUP BY supply_category_id) l
                     ON l.supply_category_id=s.supply_category_id
                    """;
            }
            case "movements"->{select="SELECT s.*,c.name,c.code,u.display_name AS actor_name";base=" FROM stock_movements s JOIN supply_categories c ON c.id=s.supply_category_id LEFT JOIN users u ON u.id=s.performed_by_user_id";}
            case "allocations"->{select="SELECT s.*,c.name,c.code,d.name AS department_name,e.code AS equipment_code";base=" FROM supply_allocations s JOIN supply_categories c ON c.id=s.supply_category_id LEFT JOIN departments d ON d.id=s.department_id LEFT JOIN equipments e ON e.id=s.equipment_id";}
            default->throw ApiException.missing();
        }
        var p=Db.params("limit",size,"offset",(long)page*size);
        if(q!=null && !q.isBlank() && (kind.equals("lots") || kind.equals("lot-trace"))){
            String lot=kind.equals("lots")?"s.lot_number":"l.lot_number";
            base+=" WHERE position(lower(:q) in lower(concat_ws(' ',c.code,c.name,"+lot+")))>0";
            p.put("q",q.trim());
        }
        String order=kind.equals("lots")?"s.expiry_date,s.id":"s.id DESC";
        return PageResult.of(db.list(select+base+" ORDER BY "+order+" LIMIT :limit OFFSET :offset",p),page,size,db.scalar("SELECT count(*)"+base,p));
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
        String lotNumber=in.text("lotNumber",80,false);
        LocalDate expiry=in.date("expiryDate",false);
        if((lotNumber==null)!=(expiry==null) || (lotNumber!=null && !kind.equals("receipt")))
            throw ApiException.bad("Nhập cùng số lô và hạn dùng trên phiếu nhập. Khi cấp phát, hệ thống chọn lô theo hạn dùng.");
        if(previous.isPresent()){
            var r=previous.get();
            if(Db.id(r,"supplyCategoryId")!=category||Db.id(r,"quantity")!=quantity||Db.id(r,"performedByUserId")!=u.id()||!type.equals(r.get("kind"))||!reference.equals(r.get("reference"))||!same(provider,r.get("providerId"))||!same(department,r.get("departmentId"))||!same(equipment,r.get("equipmentId")))throw ApiException.conflict("Mã giao dịch đã dùng cho nội dung khác.");
            if(kind.equals("receipt")){
                var old=db.find("SELECT l.lot_number,l.expiry_date FROM stock_movement_lots x JOIN stock_lots l ON l.id=x.lot_id WHERE x.movement_id=:id",Db.params("id",r.get("id"))).orElse(Map.of());
                if(!Objects.equals(lotNumber,old.get("lotNumber")) || !Objects.equals(expiry,old.get("expiryDate")))
                    throw ApiException.conflict("Mã giao dịch đã dùng cho lô khác.");
            }
            return r;
        }
        if(target!=null&&"DA_THANH_LY".equals(target.get("status")))throw ApiException.conflict("Không cấp phát mới cho thiết bị đã thanh lý.");
        long current=Db.id(stock,"quantityInStock"),next=kind.equals("receipt")?current+quantity:current-quantity;
        if(next<0)throw ApiException.conflict("Tồn kho không đủ để cấp phát.");if(next>Integer.MAX_VALUE)throw ApiException.bad("Tồn kho vượt giới hạn.");
        boolean tracked=db.scalar("SELECT count(*) FROM stock_lots WHERE supply_category_id=:category",Db.params("category",category))>0;
        if(kind.equals("receipt") && tracked && lotNumber==null) throw ApiException.bad("Vật tư này đang quản lý theo lô. Cần nhập số lô và hạn dùng.");
        if(lotNumber!=null && !tracked && current>0) throw ApiException.conflict("Vật tư còn tồn chưa xác định lô. Hãy đối chiếu tồn cũ hoặc dùng mã vật tư quản lý theo lô riêng.");
        if(lotNumber!=null && db.scalar("""
                SELECT count(*) FROM stock_lots WHERE supply_category_id=:category AND lot_number=:number AND recalled_at IS NOT NULL
                """,Db.params("category",category,"number",lotNumber))>0)
            throw ApiException.conflict("Lô đã thu hồi, không được nhập thêm.");
        Long allocation=null;
        if(kind.equals("allocate"))allocation=db.insert("INSERT INTO supply_allocations(supply_category_id,department_id,equipment_id,allocated_quantity,allocated_date,allocated_by_user_id) VALUES(:category,:dep,:eq,:quantity,now(),:actor) RETURNING id",Db.params("category",category,"dep",department,"eq",equipment,"quantity",quantity,"actor",u.id()));
        db.update("UPDATE supplies_inventory SET quantity_in_stock=:next,version=version+1 WHERE supply_category_id=:category",Db.params("next",next,"category",category));
        long id=db.insert("INSERT INTO stock_movements(supply_category_id,kind,quantity,balance_after,provider_id,allocation_id,reference,request_key,performed_by_user_id) VALUES(:category,:kind,:quantity,:balance,:provider,:allocation,:reference,:key,:actor) RETURNING id",Db.params("category",category,"kind",type,"quantity",quantity,"balance",next,"provider",provider,"allocation",allocation,"reference",reference,"key",key,"actor",u.id()));
        if(lotNumber!=null) receiveLot(category,id,lotNumber,expiry,quantity);
        if(kind.equals("allocate") && tracked) issueLots(category,id,quantity);
        return db.one("SELECT * FROM stock_movements WHERE id=:id",Db.params("id",id));
    }
    @Transactional
    public void recall(CurrentUser user,long id,Map<String,Object> body) {
        user.require("STOCK_MANAGE");
        var in=new Input(body);
        var args=Db.params("id",id,"actor",user.id(),"reason",in.text("reason",500,true),"ref",in.text("reference",120,true));
        // Same lock order as receipt and FEFO allocation.
        db.one("""
            SELECT s.id FROM supplies_inventory s JOIN stock_lots l ON l.supply_category_id=s.supply_category_id
            WHERE l.id=:id FOR UPDATE OF s
            """,args);
        if(db.update("""
            UPDATE stock_lots SET recalled_by=:actor,recalled_at=now(),recall_reason=:reason,recall_reference=:ref
            WHERE id=:id AND recalled_at IS NULL
            """,args)!=1) throw ApiException.conflict("Lô đã được thu hồi.");
        domain.event(user,"stock_lots",id,"RECALLED",(String)args.get("ref"));
    }

    @Transactional
    public void reconcile(CurrentUser user,long id,Map<String,Object> body) {
        user.require("STOCK_MANAGE");
        var in=new Input(body);
        int returned=in.quantity("returned",true);
        var args=Db.params("id",id,"actor",user.id(),"returned",returned,"note",in.text("note",500,true));
        var row=db.one("""
            SELECT x.lot_id,x.quantity FROM stock_movement_lots x JOIN stock_lots l ON x.lot_id=l.id
            JOIN stock_movements m ON m.id=x.movement_id WHERE x.id=:id AND m.kind='ALLOCATION'
            AND l.recalled_at IS NOT NULL FOR UPDATE OF x
            """,args);
        long remaining=Db.id(row,"quantity")-returned;
        if(remaining<0) throw ApiException.bad("Số thu hồi không được vượt số đã cấp theo dòng lô.");
        args.put("remaining",remaining);
        if(db.update("""
            INSERT INTO stock_recall_responses(movement_lot_id,returned,not_returned,note,recorded_by)
            VALUES(:id,:returned,:remaining,:note,:actor) ON CONFLICT DO NOTHING
            """,args)!=1) throw ApiException.conflict("Dòng cấp phát đã đối chiếu.");
        domain.event(user,"stock_lots",Db.id(row,"lotId"),"RECONCILED","Dòng cấp #"+id);
    }

    private void receiveLot(long category,long movement,String number,LocalDate expiry,int quantity){
        var p=Db.params("category",category,"number",number,"expiry",expiry,"quantity",quantity);
        var lot=db.find("""
            INSERT INTO stock_lots(supply_category_id,lot_number,expiry_date,remaining)
            VALUES(:category,:number,:expiry,:quantity)
            ON CONFLICT(supply_category_id,lot_number) DO UPDATE SET remaining=stock_lots.remaining+excluded.remaining
            WHERE stock_lots.expiry_date=excluded.expiry_date RETURNING id
            """,p).orElseThrow(()->ApiException.conflict("Lô đã có hạn dùng khác. Hãy đối chiếu nhãn lô."));
        recordLot(movement,Db.id(lot,"id"),quantity);
    }
    private void issueLots(long category,long movement,int quantity){
        // move() holds the category balance lock until both the ledger and lots commit.
        var lots=db.list("""
            SELECT id,remaining FROM stock_lots WHERE supply_category_id=:category AND remaining>0 AND recalled_at IS NULL
            AND expiry_date>=(now() AT TIME ZONE 'Asia/Ho_Chi_Minh')::date ORDER BY expiry_date,id
            """,Db.params("category",category));
        int outstanding=quantity;
        for(var lot:lots){
            long lotId=Db.id(lot,"id");
            int issued=(int)Math.min(outstanding,Db.id(lot,"remaining"));
            db.update("UPDATE stock_lots SET remaining=remaining-:qty WHERE id=:id",Db.params("qty",issued,"id",lotId));
            recordLot(movement,lotId,issued);
            outstanding-=issued;
            if(outstanding==0)return;
        }
        throw ApiException.conflict("Không đủ tồn khả dụng sau khi loại lô hết hạn và lô thu hồi.");
    }
    private void recordLot(long movement,long lot,int quantity){
        db.update("INSERT INTO stock_movement_lots(movement_id,lot_id,quantity) VALUES(:movement,:lot,:quantity)",
            Db.params("movement",movement,"lot",lot,"quantity",quantity));
    }
    private boolean same(Long expected,Object actual){return expected==null?actual==null:actual instanceof Number n&&expected.longValue()==n.longValue();}
}
