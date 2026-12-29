package com.dream.system.typehandler.handler;

import java.io.ByteArrayInputStream;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

/**
 * byte[] 与二进制列的转换器。
 * 直接通过 getBytes 读取内容，避免依赖不同驱动返回的 Blob 对象生命周期。
 */
public class BlobTypeHandler extends BaseTypeHandler<byte[]> {

    @Override
    public void setParameter(PreparedStatement ps, int index, byte[] parameter, int jdbcType) throws SQLException {
        ByteArrayInputStream byteArrayInputStream = new ByteArrayInputStream(parameter);
        ps.setBinaryStream(index, byteArrayInputStream, parameter.length);
    }

    @Override
    public byte[] getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        return rs.getBytes(index);
    }

    @Override
    public byte[] getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        return rs.getBytes(column);
    }

    @Override
    public int getNullType() {
        // byte[] 的主映射类型是 BLOB。
        return Types.BLOB;
    }
}
