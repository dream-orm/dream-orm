package com.dream.system.typehandler.handler;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

/**
 * Byte[] 类型处理器。
 * 将装箱字节数组与 JDBC 二进制字节数组互转，并拒绝无法表示为单字节的 null 元素。
 */
public class BoxedByteArrayTypeHandler extends BaseTypeHandler<Byte[]> {
    @Override
    public void setParameter(PreparedStatement ps, int index, Byte[] parameter, int jdbcType) throws SQLException {
        byte[] bytes = new byte[parameter.length];
        for (int i = 0; i < parameter.length; i++) {
            if (parameter[i] == null) {
                throw new SQLException("Byte[] 第" + (i + 1) + "个元素不能为 null");
            }
            bytes[i] = parameter[i];
        }
        ps.setBytes(index, bytes);
    }

    @Override
    public Byte[] getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        return box(rs.getBytes(index));
    }

    @Override
    public Byte[] getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        return box(rs.getBytes(column));
    }

    @Override
    public int getNullType() {
        return Types.BLOB;
    }

    private Byte[] box(byte[] bytes) {
        if (bytes == null) {
            return null;
        }
        Byte[] result = new Byte[bytes.length];
        for (int i = 0; i < bytes.length; i++) {
            result[i] = bytes[i];
        }
        return result;
    }
}
