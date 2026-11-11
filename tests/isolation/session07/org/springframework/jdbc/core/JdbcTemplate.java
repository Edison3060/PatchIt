package org.springframework.jdbc.core;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.List;
public class JdbcTemplate {
    public interface Mapper<T> {T mapRow(ResultSet rs, int index) throws SQLException;}
    public int update(String sql, Object... args) {throw new UnsupportedOperationException();}
    public <T> List<T> query(String sql, Mapper<T> mapper, Object... args) {throw new UnsupportedOperationException();}
}
