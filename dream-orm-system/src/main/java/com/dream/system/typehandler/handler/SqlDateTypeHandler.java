package com.dream.system.typehandler.handler;

import java.sql.*;

/**
 * java.sql.Date 类型处理器。
 * 直接使用 JDBC 的 setDate/getDate，保持 DATE 类型本身的日期精度。
 */
public class SqlDateTypeHandler extends BaseTypeHandler<Date> {
    @Override
    public void setParameter(PreparedStatement ps, int index, Date parameter, int jdbcType) throws SQLException {
        ps.setDate(index, parameter);
    }

    @Override
    public Date getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        Date date = rs.getDate(index);
        return date == null || rs.wasNull() ? null : date;
    }

    @Override
    public Date getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        Date date = rs.getDate(column);
        return date == null || rs.wasNull() ? null : date;
    }

    @Override
    public int getNullType() {
        return Types.DATE;
    }
}
