package com.dream.system.typehandler.handler;

import java.sql.*;
import java.util.Date;

/**
 * java.util.Date 类型处理器。
 * DATE 列读写日期，其他类型按 Timestamp 保留毫秒时刻信息。
 */
public class UtilDateTypeHandler extends BaseTypeHandler<Date> {
    @Override
    public void setParameter(PreparedStatement ps, int index, Date parameter, int jdbcType) throws SQLException {
        if (jdbcType == Types.DATE) {
            ps.setDate(index, new java.sql.Date(parameter.getTime()));
        } else {
            ps.setTimestamp(index, new Timestamp(parameter.getTime()));
        }
    }

    @Override
    public Date getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        if (jdbcType == Types.DATE) {
            java.sql.Date date = rs.getDate(index);
            return date == null || rs.wasNull()
                    ? null
                    : new Date(date.getTime());
        }
        Timestamp timestamp = rs.getTimestamp(index);
        if (timestamp == null || rs.wasNull()) {
            return null;
        }
        return new Date(timestamp.getTime());
    }

    @Override
    public Date getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        if (jdbcType == Types.DATE) {
            java.sql.Date date = rs.getDate(column);
            return date == null || rs.wasNull()
                    ? null
                    : new Date(date.getTime());
        }
        Timestamp timestamp = rs.getTimestamp(column);
        if (timestamp == null || rs.wasNull()) {
            return null;
        }
        return new Date(timestamp.getTime());
    }

    @Override
    public int getNullType() {
        // java.util.Date 默认保留时间戳精度，目标列明确为 DATE 时再单独按日期处理。
        return Types.TIMESTAMP;
    }
}
