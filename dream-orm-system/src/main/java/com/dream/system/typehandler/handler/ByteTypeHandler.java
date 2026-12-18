package com.dream.system.typehandler.handler;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

/**
 * Byte 类型处理器，在单字节数值与 JDBC 小整数类型之间转换。
 */
public class ByteTypeHandler extends BaseTypeHandler<Byte> {
    @Override
    public void setParameter(PreparedStatement ps, int index, Byte parameter, int jdbcType) throws SQLException {
        ps.setByte(index, parameter);
    }

    @Override
    public Byte getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        byte result = rs.getByte(index);
        return result == 0 && rs.wasNull() ? null : result;
    }

    @Override
    public Byte getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        byte result = rs.getByte(column);
        return result == 0 && rs.wasNull() ? null : result;
    }

    @Override
    public int getNullType() {
        return Types.TINYINT;
    }
}
