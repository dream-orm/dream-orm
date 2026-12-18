package com.dream.system.typehandler.handler;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

/**
 * Long[] 类型处理器。
 * 优先使用兼容旧数据的逗号格式，遇到 null 或特殊内容时改用内部标记 JSON 格式无损往返。
 */
public class LongArrayTypeHandler extends BaseTypeHandler<Long[]> {

    @Override
    public void setParameter(PreparedStatement ps, int index, Long[] parameter, int jdbcType) throws SQLException {
        ps.setString(index, ArrayTypeHandlerSupport.encodeLongs(parameter));
    }

    @Override
    public Long[] getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        return read(rs.getString(index));
    }

    @Override
    public Long[] getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        return read(rs.getString(column));
    }

    @Override
    public int getNullType() {
        return Types.VARCHAR;
    }

    protected Long[] getResult(String result) {
        return ArrayTypeHandlerSupport.decodeLongs(result);
    }

    private Long[] read(String result) throws SQLException {
        try {
            return getResult(result);
        } catch (IllegalArgumentException exception) {
            throw new SQLException("无法读取 Long[] 字段", exception);
        }
    }
}
