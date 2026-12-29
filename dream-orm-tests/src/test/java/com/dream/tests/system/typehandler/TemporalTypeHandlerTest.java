package com.dream.tests.system.typehandler;

import com.dream.system.typehandler.handler.*;
import org.junit.jupiter.api.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.*;
import java.time.*;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

/**
 * 时间类型转换测试。
 * 覆盖 Date、LocalDateTime、LocalTime、Instant、OffsetTime、OffsetDateTime 和 ZonedDateTime 的 JDBC 映射。
 */
public class TemporalTypeHandlerTest {

    @Test
    public void testTimestamp() throws Exception {
        TimeStampTypeHandler handler = new TimeStampTypeHandler();
        Timestamp zero = new Timestamp(0L);
        ResultSet sqlNull = resultSet("getTimestamp", zero, true);
        assertNull(handler.getResult(sqlNull, 1, Types.TIMESTAMP));
        assertNull(handler.getResult(sqlNull, "ts", Types.TIMESTAMP));
        ResultSet epoch = resultSet("getTimestamp", zero, false);
        assertEquals(zero, handler.getResult(epoch, 1, Types.TIMESTAMP));
        assertEquals(zero, handler.getResult(epoch, "ts", Types.TIMESTAMP));
    }

    @Test
    public void testLocalDate() throws Exception {
        LocalDateTypeHandler handler = new LocalDateTypeHandler();
        Date zero = Date.valueOf("1970-01-01");
        ResultSet sqlNull = resultSet("getDate", zero, true);
        assertNull(handler.getResult(sqlNull, 1, Types.DATE));
        assertNull(handler.getResult(sqlNull, "day", Types.DATE));
        ResultSet epoch = resultSet("getDate", zero, false);
        assertEquals(LocalDate.of(1970, 1, 1), handler.getResult(epoch, 1, Types.DATE));
        assertEquals(LocalDate.of(1970, 1, 1), handler.getResult(epoch, "day", Types.DATE));
    }

    @Test
    public void testLocalDateTime() throws Exception {
        LocalDateTimeTypeHandler handler = new LocalDateTimeTypeHandler();
        Timestamp zero = new Timestamp(0L);
        ResultSet sqlNull = resultSet("getTimestamp", zero, true);
        assertNull(handler.getResult(sqlNull, 1, Types.TIMESTAMP));
        assertNull(handler.getResult(sqlNull, "ts", Types.TIMESTAMP));
        ResultSet epoch = resultSet("getTimestamp", zero, false);
        assertEquals(zero.toLocalDateTime(), handler.getResult(epoch, 1, Types.TIMESTAMP));
        assertEquals(zero.toLocalDateTime(), handler.getResult(epoch, "ts", Types.TIMESTAMP));

        Date date = Date.valueOf("2020-02-03");
        ResultSet dateResult = resultSet("getDate", date, false);
        assertEquals(LocalDateTime.of(2020, 2, 3, 0, 0),
                handler.getResult(dateResult, 1, Types.DATE));
        assertEquals(LocalDateTime.of(2020, 2, 3, 0, 0),
                handler.getResult(dateResult, "day", Types.DATE));
    }

    @Test
    public void testSqlDate() throws Exception {
        SqlDateTypeHandler handler = new SqlDateTypeHandler();
        Date zero = Date.valueOf("1970-01-01");
        ResultSet sqlNull = resultSet("getDate", zero, true);
        assertNull(handler.getResult(sqlNull, 1, Types.DATE));
        assertNull(handler.getResult(sqlNull, "day", Types.DATE));
        ResultSet epoch = resultSet("getDate", zero, false);
        assertEquals(zero, handler.getResult(epoch, 1, Types.DATE));
        assertEquals(zero, handler.getResult(epoch, "day", Types.DATE));
    }

    @Test
    public void testUtilDate() throws Exception {
        UtilDateTypeHandler handler = new UtilDateTypeHandler();
        Date sqlDate = Date.valueOf("1970-01-01");
        ResultSet sqlNull = resultSet("getDate", sqlDate, true);
        assertNull(handler.getResult(sqlNull, 1, Types.DATE));
        assertNull(handler.getResult(sqlNull, "day", Types.DATE));
        ResultSet dateResult = resultSet("getDate", sqlDate, false);
        assertEquals(sqlDate.getTime(),
                handler.getResult(dateResult, 1, Types.DATE).getTime());
        assertEquals(sqlDate.getTime(),
                handler.getResult(dateResult, "day", Types.DATE).getTime());

        Timestamp timestamp = Timestamp.valueOf("2020-02-03 04:05:06");
        ResultSet timestampResult = resultSet("getTimestamp", timestamp, false);
        assertEquals(timestamp.getTime(),
                handler.getResult(timestampResult, 1, Types.TIMESTAMP).getTime());
        assertEquals(timestamp.getTime(),
                handler.getResult(timestampResult, "ts", Types.TIMESTAMP).getTime());
    }

    @Test
    public void testTime() throws Exception {
        TimeTypeHandler handler = new TimeTypeHandler();
        Time zero = new Time(0L);
        ResultSet sqlNull = resultSet("getTime", zero, true);
        assertNull(handler.getResult(sqlNull, 1, Types.TIME));
        assertNull(handler.getResult(sqlNull, "clock", Types.TIME));
        ResultSet epoch = resultSet("getTime", zero, false);
        assertEquals(zero, handler.getResult(epoch, 1, Types.TIME));
        assertEquals(zero, handler.getResult(epoch, "clock", Types.TIME));
    }

    @Test
    public void testInstant() throws Exception {
        InstantTypeHandler handler = new InstantTypeHandler();
        Timestamp zero = new Timestamp(0L);
        ResultSet sqlNull = resultSet("getTimestamp", zero, true);
        assertNull(handler.getResult(sqlNull, 1, Types.TIMESTAMP));
        assertNull(handler.getResult(sqlNull, "ts", Types.TIMESTAMP));
        ResultSet epoch = resultSet("getTimestamp", zero, false);
        assertEquals(Instant.EPOCH, handler.getResult(epoch, 1, Types.TIMESTAMP));
        assertEquals(Instant.EPOCH, handler.getResult(epoch, "ts", Types.TIMESTAMP));
    }

    @Test
    public void writesUseJdbcMethodsMatchingTheDeclaredType() throws Exception {
        RecordingStatement statement = new RecordingStatement();

        Date date = Date.valueOf("2020-02-03");
        new SqlDateTypeHandler().setParam(statement.proxy(), 1, date, Types.DATE);
        assertEquals("setDate", statement.lastMethod);
        assertEquals(date, statement.arguments[1]);

        statement.clear();
        new UtilDateTypeHandler().setParam(statement.proxy(), 2, date, Types.DATE);
        assertEquals("setDate", statement.lastMethod);

        statement.clear();
        Timestamp timestamp = Timestamp.valueOf("2020-02-03 04:05:06");
        new UtilDateTypeHandler().setParam(statement.proxy(), 3, timestamp, Types.TIMESTAMP);
        assertEquals("setTimestamp", statement.lastMethod);

        statement.clear();
        LocalDateTime localDateTime = LocalDateTime.of(2020, 2, 3, 4, 5, 6);
        new LocalDateTimeTypeHandler().setParam(statement.proxy(), 4, localDateTime, Types.DATE);
        assertEquals("setDate", statement.lastMethod);

        statement.clear();
        new LocalDateTimeTypeHandler().setParam(statement.proxy(), 5, localDateTime, Types.TIMESTAMP);
        assertEquals("setTimestamp", statement.lastMethod);
    }

    @Test
    public void nullParametersUseConsistentJdbcTypes() throws Exception {
        RecordingStatement statement = new RecordingStatement();

        new LocalDateTimeTypeHandler().setParam(statement.proxy(), 1, null, Types.NULL);
        assertEquals("setNull", statement.lastMethod);
        assertEquals(Types.TIMESTAMP, statement.arguments[1]);

        statement.clear();
        new UtilDateTypeHandler().setParam(statement.proxy(), 2, null, Types.NULL);
        assertEquals(Types.TIMESTAMP, statement.arguments[1]);
    }

    @Test
    public void javaTimeHandlersRoundTripBothAccessModes() throws Exception {
        LocalTime localTime = LocalTime.of(12, 13, 14);
        LocalTimeTypeHandler localTimeHandler = new LocalTimeTypeHandler();
        ResultSet timeResult = resultSet("getTime", Time.valueOf(localTime), false);
        assertEquals(localTime, localTimeHandler.getResult(timeResult, 1, Types.TIME));
        assertEquals(localTime, localTimeHandler.getResult(timeResult, "clock", Types.TIME));

        OffsetDateTime offsetDateTime =
                OffsetDateTime.of(2020, 2, 3, 4, 5, 6, 0, ZoneOffset.ofHours(8));
        OffsetDateTimeTypeHandler offsetDateTimeHandler =
                new OffsetDateTimeTypeHandler();
        ResultSet offsetDateTimeResult = resultSet(
                "getObject",
                offsetDateTime,
                false
        );
        assertEquals(
                offsetDateTime,
                offsetDateTimeHandler.getResult(
                        offsetDateTimeResult,
                        1,
                        Types.TIMESTAMP_WITH_TIMEZONE
                )
        );
        assertEquals(
                offsetDateTime,
                offsetDateTimeHandler.getResult(
                        offsetDateTimeResult,
                        "ts",
                        Types.TIMESTAMP_WITH_TIMEZONE
                )
        );

        ZonedDateTimeTypeHandler zonedDateTimeHandler =
                new ZonedDateTimeTypeHandler();
        assertEquals(
                offsetDateTime.toZonedDateTime(),
                zonedDateTimeHandler.getResult(
                        offsetDateTimeResult,
                        1,
                        Types.TIMESTAMP_WITH_TIMEZONE
                )
        );

        OffsetTime offsetTime = OffsetTime.of(localTime, ZoneOffset.ofHours(8));
        OffsetTimeTypeHandler offsetTimeHandler = new OffsetTimeTypeHandler();
        ResultSet offsetTimeResult = resultSet("getObject", offsetTime, false);
        assertEquals(
                offsetTime,
                offsetTimeHandler.getResult(
                        offsetTimeResult,
                        1,
                        Types.TIME_WITH_TIMEZONE
                )
        );

        YearMonth yearMonth = YearMonth.of(2020, 2);
        YearMonthTypeHandler yearMonthHandler = new YearMonthTypeHandler();
        ResultSet yearMonthResult = resultSet("getString", "2020-02", false);
        assertEquals(
                yearMonth,
                yearMonthHandler.getResult(
                        yearMonthResult,
                        1,
                        Types.VARCHAR
                )
        );

        RecordingStatement statement = new RecordingStatement();
        yearMonthHandler.setParam(
                statement.proxy(),
                1,
                yearMonth,
                Types.VARCHAR
        );
        assertEquals("setString", statement.lastMethod);
        assertEquals("2020-02", statement.arguments[1]);
        yearMonthHandler.setParam(
                statement.proxy(),
                2,
                yearMonth,
                Types.DATE
        );
        assertEquals("setDate", statement.lastMethod);
    }

    private ResultSet resultSet(final String getter, final Object value, final boolean wasNull) {
        return (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class[]{ResultSet.class},
                new InvocationHandler() {
                    @Override
                    public Object invoke(Object proxy, Method method, Object[] args) {
                        String name = method.getName();
                        if ("wasNull".equals(name)) {
                            return wasNull;
                        }
                        if (getter.equals(name)) {
                            return value;
                        }
                        Class<?> returnType = method.getReturnType();
                        if (returnType == boolean.class) {
                            return false;
                        }
                        if (returnType == int.class) {
                            return 0;
                        }
                        if (returnType == long.class) {
                            return 0L;
                        }
                        return null;
                    }
                });
    }

    /**
     * 记录时间类型 PreparedStatement 参数写入过程的测试代理。
     */
    private static class RecordingStatement {
        private String lastMethod;
        private Object[] arguments;

        PreparedStatement proxy() {
            return (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(),
                    new Class[]{PreparedStatement.class},
                    (proxy, method, args) -> {
                        lastMethod = method.getName();
                        arguments = args;
                        return null;
                    }
            );
        }

        void clear() {
            lastMethod = null;
            arguments = null;
        }
    }
}
