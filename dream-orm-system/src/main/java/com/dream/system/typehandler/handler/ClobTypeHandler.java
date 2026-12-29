package com.dream.system.typehandler.handler;

import java.sql.*;

/**
 * java.sql.Clob 类型处理器。
 * 将数据库大文本对象直接交给调用方，不主动读取或关闭底层流。
 */
public class ClobTypeHandler extends BaseTypeHandler<Clob> {
    @Override
    public void setParameter(PreparedStatement ps, int index, Clob parameter, int jdbcType) throws SQLException {
        ps.setClob(index, parameter);
    }

    @Override
    public Clob getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        Clob value = rs.getClob(index);
        return value == null || rs.wasNull() ? null : value;
    }

    @Override
    public Clob getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        Clob value = rs.getClob(column);
        return value == null || rs.wasNull() ? null : value;
    }

    @Override
    public int getNullType() {
        return Types.CLOB;
    }
}
