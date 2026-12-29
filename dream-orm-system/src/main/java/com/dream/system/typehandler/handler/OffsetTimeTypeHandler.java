package com.dream.system.typehandler.handler;

import java.sql.*;
import java.time.OffsetTime;
import java.time.ZoneOffset;

/**
 * OffsetTime 类型处理器。
 * 支持带偏移量的时间对象；只有旧驱动返回不带时区的 TIME 时按 UTC 补齐偏移。
 */
public class OffsetTimeTypeHandler extends BaseTypeHandler<OffsetTime> {
    @Override
    public void setParameter(PreparedStatement ps, int index, OffsetTime parameter, int jdbcType) throws SQLException {
        if (jdbcType == Types.TIME) {
            ps.setTime(index, Time.valueOf(parameter.toLocalTime()));
        } else {
            ps.setObject(index, parameter);
        }
    }

    @Override
    public OffsetTime getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        Object value = jdbcType == Types.TIME
                ? rs.getTime(index)
                : rs.getObject(index);
        return convert(value, rs.wasNull());
    }

    @Override
    public OffsetTime getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        Object value = jdbcType == Types.TIME
                ? rs.getTime(column)
                : rs.getObject(column);
        return convert(value, rs.wasNull());
    }

    @Override
    public int getNullType() {
        return Types.TIME_WITH_TIMEZONE;
    }

    private OffsetTime convert(Object value, boolean wasNull) throws SQLException {
        if (value == null || wasNull) {
            return null;
        }
        if (value instanceof OffsetTime) {
            return (OffsetTime) value;
        }
        if (value instanceof Time) {
            // JDBC TIME 不包含偏移量；按 UTC 解释，避免结果依赖 JVM 时区。
            return ((Time) value).toLocalTime().atOffset(ZoneOffset.UTC);
        }
        try {
            return OffsetTime.parse(
                    TemporalTypeHandlerSupport.normalizeOffset(
                            value.toString()
                    )
            );
        } catch (RuntimeException exception) {
            throw new SQLException("无法将“" + value + "”转换为 OffsetTime", exception);
        }
    }
}
