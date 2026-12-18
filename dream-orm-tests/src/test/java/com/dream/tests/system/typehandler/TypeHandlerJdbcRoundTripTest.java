package com.dream.tests.system.typehandler;

import com.dream.system.typehandler.handler.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.*;
import java.time.*;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 类型处理器真实 JDBC 往返测试。
 * 使用 H2 验证新增标量、时间、二进制和数组类型处理器经过 PreparedStatement/ResultSet 后数据不丢失。
 */
class TypeHandlerJdbcRoundTripTest {

    @Test
    void builtInHandlersRoundTripThroughRealJdbcCalls() throws Exception {
        String url = "jdbc:h2:mem:type_handler_round_trip;DB_CLOSE_DELAY=-1";
        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement()) {
            statement.execute("CREATE TABLE IF NOT EXISTS type_handler_cases ("
                    + "code VARCHAR(40) PRIMARY KEY,"
                    + "char_value CHAR(1),"
                    + "bigint_value BIGINT,"
                    + "decimal_value DECIMAL(30,0),"
                    + "uuid_value UUID,"
                    + "date_value DATE,"
                    + "time_value TIME,"
                    + "timestamp_value TIMESTAMP,"
                    + "blob_value BLOB,"
                    + "boxed_blob BLOB,"
                    + "string_array VARCHAR(2000),"
                    + "long_array VARCHAR(2000),"
                    + "bool_value BOOLEAN,"
                    + "offset_timestamp TIMESTAMP WITH TIME ZONE,"
                    + "offset_time TIME WITH TIME ZONE,"
                    + "clob_value CLOB,"
                    + "nclob_value NCLOB,"
                    + "year_month DATE"
                    + ")");
            statement.execute("DELETE FROM type_handler_cases");
        }

        Date date = Date.valueOf("2020-02-03");
        Time time = Time.valueOf("04:05:06");
        Timestamp timestamp = Timestamp.valueOf("2020-02-03 04:05:06");
        UUID uuid = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        byte[] bytes = new byte[]{1, 2, 3, (byte) 255};
        String[] strings = new String[]{
                "a,b",
                null,
                "",
                "中文",
                " "
        };
        Long[] longs = new Long[]{1L, null, -9L};
        OffsetDateTime offsetDateTime =
                OffsetDateTime.of(2020, 2, 3, 4, 5, 6, 0, ZoneOffset.ofHours(8));
        OffsetTime offsetTime =
                OffsetTime.of(4, 5, 6, 0, ZoneOffset.ofHours(8));
        YearMonth yearMonth = YearMonth.of(2020, 2);

        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             PreparedStatement ps = connection.prepareStatement(
                     "INSERT INTO type_handler_cases("
                             + "code,char_value,bigint_value,decimal_value,"
                             + "uuid_value,date_value,time_value,timestamp_value,"
                             + "blob_value,boxed_blob,string_array,long_array,"
                             + "bool_value,offset_timestamp,offset_time,"
                             + "clob_value,nclob_value,year_month)"
                             + " VALUES(?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?,?)"
             )) {
            new StringTypeHandler().setParam(ps, 1, "row", Types.VARCHAR);
            new CharacterTypeHandler().setParam(ps, 2, 'A', Types.CHAR);
            new BigIntegerTypeHandler().setParam(
                    ps,
                    3,
                    new BigInteger("9000000000000000000"),
                    Types.BIGINT
            );
            new BigDecimalTypeHandler().setParam(
                    ps,
                    4,
                    new BigDecimal("12345678901234567890"),
                    Types.DECIMAL
            );
            new UUIDTypeHandler().setParam(ps, 5, uuid, Types.OTHER);
            new SqlDateTypeHandler().setParam(ps, 6, date, Types.DATE);
            new TimeTypeHandler().setParam(ps, 7, time, Types.TIME);
            new TimeStampTypeHandler().setParam(
                    ps,
                    8,
                    timestamp,
                    Types.TIMESTAMP
            );
            new BlobTypeHandler().setParam(ps, 9, bytes, Types.BLOB);
            new BoxedByteArrayTypeHandler().setParam(
                    ps,
                    10,
                    new Byte[]{4, 5, 6},
                    Types.BLOB
            );
            new StringArrayTypeHandler().setParam(
                    ps,
                    11,
                    strings,
                    Types.VARCHAR
            );
            new LongArrayTypeHandler().setParam(
                    ps,
                    12,
                    longs,
                    Types.VARCHAR
            );
            new BooleanTypeHandler().setParam(ps, 13, true, Types.BOOLEAN);
            new OffsetDateTimeTypeHandler().setParam(
                    ps,
                    14,
                    offsetDateTime,
                    Types.TIMESTAMP_WITH_TIMEZONE
            );
            new OffsetTimeTypeHandler().setParam(
                    ps,
                    15,
                    offsetTime,
                    Types.TIME_WITH_TIMEZONE
            );
            Clob clob = connection.createClob();
            clob.setString(1, "large text");
            NClob nClob = connection.createNClob();
            nClob.setString(1, "国标文本");
            new ClobTypeHandler().setParam(ps, 16, clob, Types.CLOB);
            new NClobTypeHandler().setParam(ps, 17, nClob, Types.NCLOB);
            new YearMonthTypeHandler().setParam(
                    ps,
                    18,
                    yearMonth,
                    Types.DATE
            );
            ps.executeUpdate();
        }

        try (Connection connection = DriverManager.getConnection(url, "sa", "");
             Statement statement = connection.createStatement();
             ResultSet rs = statement.executeQuery(
                     "SELECT * FROM type_handler_cases WHERE code='row'"
             )) {
            assertTrue(rs.next());
            assertEquals("row", new StringTypeHandler()
                    .getResult(rs, "code", Types.VARCHAR));
            assertEquals('A', new CharacterTypeHandler()
                    .getResult(rs, 2, Types.CHAR));
            assertEquals(
                    new BigInteger("9000000000000000000"),
                    new BigIntegerTypeHandler().getResult(
                            rs,
                            "bigint_value",
                            Types.BIGINT
                    )
            );
            assertEquals(
                    new BigDecimal("12345678901234567890"),
                    new BigDecimalTypeHandler().getResult(
                            rs,
                            4,
                            Types.DECIMAL
                    )
            );
            assertEquals(
                    uuid,
                    new UUIDTypeHandler().getResult(rs, "uuid_value", Types.OTHER)
            );
            assertEquals(
                    date,
                    new SqlDateTypeHandler().getResult(
                            rs,
                            "date_value",
                            Types.DATE
                    )
            );
            assertEquals(
                    time,
                    new TimeTypeHandler().getResult(rs, 7, Types.TIME)
            );
            assertEquals(
                    timestamp,
                    new TimeStampTypeHandler().getResult(
                            rs,
                            "timestamp_value",
                            Types.TIMESTAMP
                    )
            );
            assertArrayEquals(
                    bytes,
                    new BlobTypeHandler().getResult(rs, "blob_value", Types.BLOB)
            );
            assertArrayEquals(
                    new Byte[]{4, 5, 6},
                    new BoxedByteArrayTypeHandler().getResult(
                            rs,
                            10,
                            Types.BLOB
                    )
            );
            assertArrayEquals(
                    strings,
                    new StringArrayTypeHandler().getResult(
                            rs,
                            "string_array",
                            Types.VARCHAR
                    )
            );
            assertArrayEquals(
                    longs,
                    new LongArrayTypeHandler().getResult(
                            rs,
                            12,
                            Types.VARCHAR
                    )
            );
            assertTrue(
                    new BooleanTypeHandler().getResult(
                            rs,
                            "bool_value",
                            Types.BOOLEAN
                    )
            );
            assertEquals(
                    LocalDateTime.of(2020, 2, 3, 4, 5, 6),
                    new LocalDateTimeTypeHandler().getResult(
                            rs,
                            "timestamp_value",
                            Types.TIMESTAMP
                    )
            );
            assertEquals(
                    LocalTime.of(4, 5, 6),
                    new LocalTimeTypeHandler().getResult(
                            rs,
                            "time_value",
                            Types.TIME
                    )
            );
            assertEquals(
                    offsetDateTime,
                    new OffsetDateTimeTypeHandler().getResult(
                            rs,
                            "offset_timestamp",
                            Types.TIMESTAMP_WITH_TIMEZONE
                    )
            );
            assertEquals(
                    offsetDateTime.toZonedDateTime(),
                    new ZonedDateTimeTypeHandler().getResult(
                            rs,
                            "offset_timestamp",
                            Types.TIMESTAMP_WITH_TIMEZONE
                    )
            );
            assertEquals(
                    offsetTime,
                    new OffsetTimeTypeHandler().getResult(
                            rs,
                            "offset_time",
                            Types.TIME_WITH_TIMEZONE
                    )
            );
            assertEquals(
                    "large text",
                    new ClobTypeHandler().getResult(
                            rs,
                            "clob_value",
                            Types.CLOB
                    ).getSubString(1, 10)
            );
            assertEquals(
                    "国标文本",
                    new NClobTypeHandler().getResult(
                            rs,
                            "nclob_value",
                            Types.NCLOB
                    ).getSubString(1, 4)
            );
            assertEquals(
                    yearMonth,
                    new YearMonthTypeHandler().getResult(
                            rs,
                            18,
                            Types.DATE
                    )
            );
            assertFalse(rs.next());
        }
    }
}
