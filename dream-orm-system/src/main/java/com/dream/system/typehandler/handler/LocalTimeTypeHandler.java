package com.dream.system.typehandler.handler;

import java.sql.*;
import java.time.LocalTime;

/**
 * LocalTime 类型处理器。
 * 通过 JDBC TIME 类型读写不带日期和时区的本地时间。
 */
public class LocalTimeTypeHandler extends BaseTypeHandler<LocalTime> {
    @Override
    public void setParameter(PreparedStatement ps, int index, LocalTime parameter, int jdbcType) throws SQLException {
        ps.setTime(index, Time.valueOf(parameter));
    }

    @Override
    public LocalTime getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        return convert(rs.getTime(index), rs.wasNull());
    }

    @Override
    public LocalTime getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        return convert(rs.getTime(column), rs.wasNull());
    }

    @Override
    public int getNullType() {
        return Types.TIME;
    }

    private LocalTime convert(Time value, boolean wasNull) {
        return value == null || wasNull ? null : value.toLocalTime();
    }
}
