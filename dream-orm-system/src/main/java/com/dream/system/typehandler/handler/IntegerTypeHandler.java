package com.dream.system.typehandler.handler;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;

/**
 * Integer 类型处理器，使用 JDBC int 读写 32 位整数。
 */
public class IntegerTypeHandler extends BaseTypeHandler<Integer> {
    @Override
    public void setParameter(PreparedStatement ps, int index, Integer parameter, int jdbcType) throws SQLException {
        ps.setInt(index, parameter);
    }

    @Override
    public Integer getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        int result = rs.getInt(index);
        return result == 0 && rs.wasNull() ? null : result;
    }

    @Override
    public Integer getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        int result = rs.getInt(column);
        return result == 0 && rs.wasNull() ? null : result;
    }

    @Override
    public int getNullType() {
        return Types.INTEGER;
    }
}
