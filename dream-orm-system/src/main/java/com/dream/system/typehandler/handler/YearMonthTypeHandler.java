package com.dream.system.typehandler.handler;

import java.sql.*;
import java.time.YearMonth;
import java.time.format.DateTimeParseException;

/**
 * YearMonth 类型处理器。
 * 文本列使用 {@code YYYY-MM}，DATE 列按当月第 1 天写入并在读取时丢弃日期部分。
 */
public class YearMonthTypeHandler extends BaseTypeHandler<YearMonth> {
    @Override
    public void setParameter(PreparedStatement ps, int index, YearMonth parameter, int jdbcType) throws SQLException {
        if (jdbcType == Types.DATE) {
            ps.setDate(index, Date.valueOf(parameter.atDay(1)));
        } else {
            ps.setString(index, parameter.toString());
        }
    }

    @Override
    public YearMonth getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        if (jdbcType == Types.DATE) {
            Date date = rs.getDate(index);
            return date == null || rs.wasNull()
                    ? null
                    : YearMonth.from(date.toLocalDate());
        }
        return convert(rs.getString(index));
    }

    @Override
    public YearMonth getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        if (jdbcType == Types.DATE) {
            Date date = rs.getDate(column);
            return date == null || rs.wasNull()
                    ? null
                    : YearMonth.from(date.toLocalDate());
        }
        return convert(rs.getString(column));
    }

    @Override
    public int getNullType() {
        return Types.VARCHAR;
    }

    private YearMonth convert(String value) throws SQLException {
        if (value == null || value.trim().isEmpty()) {
            return null;
        }
        try {
            return YearMonth.parse(value.trim());
        } catch (DateTimeParseException exception) {
            throw new SQLException("无法将“" + value + "”转换为 YearMonth", exception);
        }
    }
}
