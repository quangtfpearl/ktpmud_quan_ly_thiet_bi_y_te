package vn.edu.qltbyt.common;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.*;

/** Strict readers for small, server-defined command contracts. Never accepts SQL identifiers. */
public final class Input {
    private final Map<String,Object> data;
    public Input(Map<String,Object> data) { this.data=data; }
    public String text(String key,int max,boolean required) {
        Object v=data.get(key);
        if(v==null || v instanceof String && ((String)v).isBlank()) { if(required) throw ApiException.bad("Thiếu trường "+key+"."); return null; }
        if(!(v instanceof String s) || s.trim().length()>max) throw ApiException.bad("Trường "+key+" không hợp lệ (tối đa "+max+" ký tự).");
        return ((String)v).trim();
    }
    public Long id(String key,boolean required) {
        Long v=integer(key,required); if(v!=null && v<=0) throw ApiException.bad(key+" phải lớn hơn 0."); return v;
    }
    public Long integer(String key,boolean required) {
        Object v=data.get(key); if(v==null) { if(required) throw ApiException.bad("Thiếu trường "+key+"."); return null; }
        try { if(!(v instanceof Number)) throw new ArithmeticException(); return new BigDecimal(v.toString()).longValueExact(); }
        catch(RuntimeException ex) { throw ApiException.bad(key+" phải là số nguyên hợp lệ."); }
    }
    public long version() { Long v=integer("version",true); if(v<0) throw ApiException.bad("Version không hợp lệ."); return v; }
    public String secret(String key){Object v=data.get(key);if(!(v instanceof String s)||s.isEmpty()||s.length()>72)throw ApiException.bad("Mật khẩu không hợp lệ.");return (String)v;}
    public int quantity(String key,boolean zero) { Long v=integer(key,true); if(v<(zero?0:1) || v>1_000_000_000L) throw ApiException.bad("Số lượng ngoài giới hạn."); return v.intValue(); }
    public BigDecimal money(String key,boolean required) {
        Object v=data.get(key); if(v==null) { if(required) throw ApiException.bad("Thiếu trường "+key+"."); return null; }
        try { if(!(v instanceof Number)) throw new ArithmeticException(); BigDecimal n=new BigDecimal(v.toString()); if(n.signum()<0 || n.scale()>2 || n.compareTo(new BigDecimal("9999999999999.99"))>0) throw new ArithmeticException(); return n; }
        catch(RuntimeException ex) { throw ApiException.bad(key+" phải là số tiền không âm, tối đa 2 số lẻ."); }
    }
    public LocalDate date(String key,boolean required) {
        String v=text(key,10,required); if(v==null) return null;
        try { return LocalDate.parse(v); } catch(RuntimeException ex) { throw ApiException.bad(key+" cần có dạng YYYY-MM-DD."); }
    }
    public Boolean bool(String key,boolean required) { Object v=data.get(key); if(v==null&&!required)return null; if(!(v instanceof Boolean))throw ApiException.bad(key+" phải là true/false.");return (Boolean)v; }
    public String choice(String key,String... values) { String v=text(key,50,true); if(!Set.of(values).contains(v)) throw ApiException.bad(key+" không hợp lệ.");return v; }
    public List<Long> ids(String key) {
        Object v=data.get(key); if(!(v instanceof List<?> a) || a.size()>200)throw ApiException.bad(key+" phải là danh sách tối đa 200 ID.");
        return a.stream().map(x->new Input(Db.params("id",x)).id("id",true)).distinct().toList();
    }
    public static void dates(LocalDate start,LocalDate end) { if(start!=null&&end!=null&&end.isBefore(start))throw ApiException.bad("Ngày kết thúc phải từ ngày bắt đầu trở đi."); }
}
