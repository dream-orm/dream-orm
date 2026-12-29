package com.dream.system.typehandler.handler;

import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.time.OffsetDateTime;
import java.time.ZonedDateTime;

/**
 * ZonedDateTime 类型处理器。
 * JDBC 与数据库通常只能可靠保存 UTC 偏移量，因此读取结果的 ZoneId 来自偏移量，
 * 不会恢复写入前的命名时区或夏令时规则。
 */
public class ZonedDateTimeTypeHandler extends BaseTypeHandler<ZonedDateTime> {
    private final OffsetDateTimeTypeHandler offsetDateTimeTypeHandler =
            new OffsetDateTimeTypeHandler();

    @Override
    public void setParameter(PreparedStatement ps, int index, ZonedDateTime parameter, int jdbcType) throws SQLException {
        offsetDateTimeTypeHandler.setParameter(
                ps,
                index,
                parameter.toOffsetDateTime(),
                jdbcType
        );
    }

    @Override
    public ZonedDateTime getResult(ResultSet rs, int index, int jdbcType) throws SQLException {
        OffsetDateTime value = offsetDateTimeTypeHandler.getResult(
                rs,
                index,
                jdbcType
        );
        return value == null ? null : value.toZonedDateTime();
    }

    @Override
    public ZonedDateTime getResult(ResultSet rs, String column, int jdbcType) throws SQLException {
        OffsetDateTime value = offsetDateTimeTypeHandler.getResult(
                rs,
                column,
                jdbcType
        );
        return value == null ? null : value.toZonedDateTime();
    }

    @Override
    public int getNullType() {
        return Types.TIMESTAMP_WITH_TIMEZONE;
    }
}
