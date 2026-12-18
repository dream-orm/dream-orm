package com.dream.system.typehandler.handler;

import java.sql.*;
import java.time.LocalDateTime;

/**
 * LocalDateTime 类型处理器。
 * 时间戳列保留日期和时分秒，DATE 列按当天零点补齐时间部分。
 */
public class LocalDateTimeTypeHandler extends BaseTypeHandler<LocalDateTime> {
    @Override
    public void setParameter(PreparedStatement ps, int index, LocalDateTime parameter, int jdbcType) throws SQLException {
        // 映射到 DATE 列时只保留日期，JDBC 层不传递时分秒。
        if (jdbcType == Types.DATE) {
            ps.setDate(index, Date.valueOf(parameter.toLocalDate()));
        } else {
            ps.setTimestamp(index, Timestamp.valueOf(parameter));
        }
    }

    @Override
    public LocalDateTime getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        if (jdbcType == Types.DATE) {
            Date date = rs.getDate(index);
            if (date == null || rs.wasNull()) {
                return null;
            }
            // DATE 列没有时间信息，补成当天起始时刻以保持 LocalDateTime 类型。
            return date.toLocalDate().atStartOfDay();
        }
        Timestamp timestamp = rs.getTimestamp(index);
        if (timestamp == null || rs.wasNull()) {
            return null;
        }
        return timestamp.toLocalDateTime();
    }

    @Override
    public LocalDateTime getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        if (jdbcType == Types.DATE) {
            Date date = rs.getDate(column);
            if (date == null || rs.wasNull()) {
                return null;
            }
            return date.toLocalDate().atStartOfDay();
        }
        Timestamp timestamp = rs.getTimestamp(column);
        if (timestamp == null || rs.wasNull()) {
            return null;
        }
        return timestamp.toLocalDateTime();
    }

    @Override
    public int getNullType() {
        // 默认按时间戳读写；只有目标列明确为 DATE 时才走上面的日期分支。
        return Types.TIMESTAMP;
    }
}
