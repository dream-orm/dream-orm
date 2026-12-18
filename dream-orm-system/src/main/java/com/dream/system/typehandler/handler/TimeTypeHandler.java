package com.dream.system.typehandler.handler;

import java.sql.*;

/**
 * Time 类型处理器，以 JDBC Time 读写仅包含时分秒的数据库时间。
 */
public class TimeTypeHandler extends BaseTypeHandler<Time> {
    @Override
    public void setParameter(PreparedStatement ps, int index, Time parameter, int jdbcType) throws SQLException {
        ps.setTime(index, parameter);
    }

    @Override
    public Time getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        Time result = rs.getTime(index);
        return result == null || rs.wasNull() ? null : result;
    }

    @Override
    public Time getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        Time result = rs.getTime(column);
        return result == null || rs.wasNull() ? null : result;
    }

    @Override
    public int getNullType() {
        return Types.TIME;
    }
}
