package org.springframework.jdbc.core;
public final class JdbcTemplate {
    public int result = 1;
    public int calls;
    public String sql;
    public Object[] args;
    public int update(String query, Object... values) {
        calls++;
        sql = query;
        args = values;
        return result;
    }
}
