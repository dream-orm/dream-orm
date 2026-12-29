package com.dream.system.typehandler.handler;

import java.sql.*;

/**
 * Timestamp 类型处理器，以 JDBC Timestamp 保留日期和纳秒时间信息。
 */
public class TimeStampTypeHandler extends BaseTypeHandler<Timestamp> {
    @Override
    public void setParameter(PreparedStatement ps, int index, Timestamp parameter, int jdbcType) throws SQLException {
        ps.setTimestamp(index, parameter);
    }

    @Override
    public Timestamp getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        Timestamp result = rs.getTimestamp(index);
        return result == null || rs.wasNull() ? null : result;
    }

    @Override
    public Timestamp getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        Timestamp result = rs.getTimestamp(column);
        return result == null || rs.wasNull() ? null : result;
    }

    @Override
    public int getNullType() {
        return Types.TIMESTAMP;
    }
}
