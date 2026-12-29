package com.dream.system.typehandler.handler;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

/**
 * String[] 类型处理器。
 * 普通内容沿用逗号分隔，遇到空数组、null、逗号或内部前缀冲突时切换为标记 JSON 格式。
 */
public class StringArrayTypeHandler extends BaseTypeHandler<String[]> {

    @Override
    public void setParameter(PreparedStatement ps, int index, String[] parameter, int jdbcType) throws SQLException {
        ps.setString(index, ArrayTypeHandlerSupport.encodeStrings(parameter));
    }

    @Override
    public String[] getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        return read(rs.getString(index));
    }

    @Override
    public String[] getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        return read(rs.getString(column));
    }

    @Override
    public int getNullType() {
        return Types.VARCHAR;
    }

    protected String[] getResult(String result) {
        return ArrayTypeHandlerSupport.decodeStrings(result);
    }

    private String[] read(String result) throws SQLException {
        try {
            return getResult(result);
        } catch (IllegalArgumentException exception) {
            throw new SQLException("无法读取 String[] 字段", exception);
        }
    }
}
