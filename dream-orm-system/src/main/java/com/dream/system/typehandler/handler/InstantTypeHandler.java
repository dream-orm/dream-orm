package com.dream.system.typehandler.handler;

import java.sql.*;
import java.time.Instant;

/**
 * Instant 类型处理器。
 * 普通列按 Timestamp 保留时刻信息，DATE 列只按 JDBC 日期读取和写入。
 */
public class InstantTypeHandler extends BaseTypeHandler<Instant> {

    @Override
    public void setParameter(PreparedStatement ps, int index, Instant parameter, int jdbcType) throws SQLException {
        // DATE 列只有日期精度，不能通过 Timestamp 额外传递时分秒。
        if (jdbcType == Types.DATE) {
            ps.setDate(index, new Date(parameter.toEpochMilli()));
        } else {
            ps.setTimestamp(index, Timestamp.from(parameter));
        }
    }

    @Override
    public int getNullType() {
        return Types.TIMESTAMP;
    }

    @Override
    public Instant getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        if (jdbcType == Types.DATE) {
            Date date = rs.getDate(index);
            if (date == null || rs.wasNull()) {
                return null;
            }
            return Instant.ofEpochMilli(date.getTime());
        }
        Timestamp timestamp = rs.getTimestamp(index);
        if (timestamp == null || rs.wasNull()) {
            return null;
        }
        return timestamp.toInstant();
    }

    @Override
    public Instant getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        if (jdbcType == Types.DATE) {
            Date date = rs.getDate(column);
            if (date == null || rs.wasNull()) {
                return null;
            }
            return Instant.ofEpochMilli(date.getTime());
        }
        Timestamp timestamp = rs.getTimestamp(column);
        if (timestamp == null || rs.wasNull()) {
            return null;
        }
        return timestamp.toInstant();
    }
}
