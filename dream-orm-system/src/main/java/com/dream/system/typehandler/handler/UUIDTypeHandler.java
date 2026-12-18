package com.dream.system.typehandler.handler;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.UUID;

/**
 * UUID 类型处理器。
 * 字符列使用标准 UUID 文本，原生 UUID 列通过 JDBC setObject/getObject 往返。
 */
public class UUIDTypeHandler extends BaseTypeHandler<UUID> {
    @Override
    public void setParameter(PreparedStatement ps, int index, UUID parameter, int jdbcType) throws SQLException {
        if (isCharacterType(jdbcType)) {
            ps.setString(index, parameter.toString());
        } else {
            ps.setObject(index, parameter);
        }
    }

    @Override
    public UUID getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        Object value = isCharacterType(jdbcType)
                ? rs.getString(index)
                : rs.getObject(index);
        return convert(value, rs.wasNull());
    }

    @Override
    public UUID getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        Object value = isCharacterType(jdbcType)
                ? rs.getString(column)
                : rs.getObject(column);
        return convert(value, rs.wasNull());
    }

    @Override
    public int getNullType() {
        return Types.OTHER;
    }

    private boolean isCharacterType(int jdbcType) {
        return jdbcType == Types.CHAR
                || jdbcType == Types.VARCHAR
                || jdbcType == Types.NCHAR
                || jdbcType == Types.NVARCHAR
                || jdbcType == Types.LONGVARCHAR
                || jdbcType == Types.LONGNVARCHAR
                || jdbcType == Types.CLOB
                || jdbcType == Types.NCLOB;
    }

    private UUID convert(Object value, boolean wasNull) throws SQLException {
        if (value == null || wasNull) {
            return null;
        }
        if (value instanceof UUID) {
            return (UUID) value;
        }
        try {
            return UUID.fromString(value.toString().trim());
        } catch (IllegalArgumentException exception) {
            throw new SQLException("无法将“" + value + "”转换为 UUID", exception);
        }
    }
}
