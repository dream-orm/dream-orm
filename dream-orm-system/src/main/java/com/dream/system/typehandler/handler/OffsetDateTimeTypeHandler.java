package com.dream.system.typehandler.handler;

import java.sql.*;
import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.ZoneId;
import java.time.ZonedDateTime;

/**
 * OffsetDateTime 类型处理器。
 * 优先保留数据库返回的偏移量；只有旧驱动返回不带时区的 Timestamp/Date 时，
 * 才按 JVM 默认时区补齐偏移。
 */
public class OffsetDateTimeTypeHandler extends BaseTypeHandler<OffsetDateTime> {
    @Override
    public void setParameter(PreparedStatement ps, int index, OffsetDateTime parameter, int jdbcType) throws SQLException {
        if (jdbcType == Types.DATE) {
            ps.setDate(index, Date.valueOf(parameter.toLocalDate()));
        } else if (jdbcType == Types.TIMESTAMP) {
            ps.setTimestamp(index, Timestamp.from(parameter.toInstant()));
        } else {
            ps.setObject(index, parameter);
        }
    }

    @Override
    public OffsetDateTime getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        Object value;
        if (jdbcType == Types.DATE) {
            value = rs.getDate(index);
        } else if (jdbcType == Types.TIMESTAMP) {
            value = rs.getTimestamp(index);
        } else {
            value = rs.getObject(index);
        }
        return convert(value, rs.wasNull());
    }

    @Override
    public OffsetDateTime getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        Object value;
        if (jdbcType == Types.DATE) {
            value = rs.getDate(column);
        } else if (jdbcType == Types.TIMESTAMP) {
            value = rs.getTimestamp(column);
        } else {
            value = rs.getObject(column);
        }
        return convert(value, rs.wasNull());
    }

    @Override
    public int getNullType() {
        return Types.TIMESTAMP_WITH_TIMEZONE;
    }

    private OffsetDateTime convert(Object value, boolean wasNull) throws SQLException {
        if (value == null || wasNull) {
            return null;
        }
        if (value instanceof OffsetDateTime) {
            return (OffsetDateTime) value;
        }
        if (value instanceof ZonedDateTime) {
            return ((ZonedDateTime) value).toOffsetDateTime();
        }
        if (value instanceof Timestamp) {
            return fromInstant(((Timestamp) value).toInstant());
        }
        if (value instanceof Date) {
            // DATE 不携带时区，使用 JVM 默认时区解释当天零点。
            return ((Date) value).toLocalDate()
                    .atStartOfDay(ZoneId.systemDefault())
                    .toOffsetDateTime();
        }
        try {
            return OffsetDateTime.parse(
                    TemporalTypeHandlerSupport.normalizeOffset(
                            value.toString()
                    )
            );
        } catch (RuntimeException exception) {
            throw new SQLException("无法将“" + value + "”转换为 OffsetDateTime", exception);
        }
    }

    private OffsetDateTime fromInstant(Instant instant) {
        return instant.atZone(ZoneId.systemDefault()).toOffsetDateTime();
    }
}
