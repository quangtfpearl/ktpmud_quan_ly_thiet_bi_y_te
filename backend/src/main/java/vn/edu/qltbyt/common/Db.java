package vn.edu.qltbyt.common;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Timestamp;
import java.time.Instant;
import java.util.*;
import org.springframework.jdbc.core.namedparam.NamedParameterJdbcTemplate;
import org.springframework.stereotype.Repository;

/** Small SQL gateway. Domain services keep explicit, parameterized SQL; no client-selected table names. */
@Repository
public class Db {
    private final NamedParameterJdbcTemplate jdbc;
    public Db(NamedParameterJdbcTemplate jdbc) { this.jdbc = jdbc; }
    public List<Map<String,Object>> list(String sql, Map<String,?> parameters) { return jdbc.query(sql, parameters, Db::row); }
    public Optional<Map<String,Object>> find(String sql, Map<String,?> parameters) { return list(sql, parameters).stream().findFirst(); }
    public Map<String,Object> one(String sql, Map<String,?> parameters) { return find(sql, parameters).orElseThrow(ApiException::missing); }
    public long scalar(String sql, Map<String,?> parameters) { return Objects.requireNonNull(jdbc.queryForObject(sql, parameters, Long.class)); }
    public long insert(String sql, Map<String,?> parameters) { return scalar(sql, parameters); }
    public int update(String sql, Map<String,?> parameters) { return jdbc.update(sql, parameters); }
    public static long id(Map<String,Object> row, String key) { return ((Number)row.get(key)).longValue(); }
    public static Map<String,Object> params(Object... values) {
        if (values.length % 2 != 0) throw new IllegalArgumentException("Expected key/value pairs");
        var result = new HashMap<String,Object>();
        for (int i=0; i<values.length; i+=2) result.put((String) values[i], values[i+1] instanceof Instant time ? Timestamp.from(time) : values[i+1]);
        return result;
    }
    private static Map<String,Object> row(ResultSet rs, int index) throws SQLException {
        var result = new LinkedHashMap<String,Object>();
        for (int i=1; i<=rs.getMetaData().getColumnCount(); i++) {
            String column = rs.getMetaData().getColumnLabel(i);
            var key = new StringBuilder(); boolean upper = false;
            for (char c : column.toCharArray()) { if (c=='_') upper=true; else { key.append(upper ? Character.toUpperCase(c) : c); upper=false; } }
            Object value = rs.getObject(i);
            if (value instanceof Timestamp timestamp) value = timestamp.toInstant();
            if (value instanceof java.sql.Date date) value = date.toLocalDate();
            result.put(key.toString(), value);
        }
        return result;
    }
}
