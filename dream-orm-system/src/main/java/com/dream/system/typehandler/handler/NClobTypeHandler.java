package com.dream.system.typehandler.handler;

import java.sql.*;

/**
 * java.sql.NClob 类型处理器。
 * 直接传递数据库国家字符集大文本对象，不主动读取或关闭底层流。
 */
public class NClobTypeHandler extends BaseTypeHandler<NClob> {
    @Override
    public void setParameter(PreparedStatement ps, int index, NClob parameter, int jdbcType) throws SQLException {
        ps.setNClob(index, parameter);
    }

    @Override
    public NClob getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        NClob value = rs.getNClob(index);
        return value == null || rs.wasNull() ? null : value;
    }

    @Override
    public NClob getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        NClob value = rs.getNClob(column);
        return value == null || rs.wasNull() ? null : value;
    }

    @Override
    public int getNullType() {
        return Types.NCLOB;
    }
}
