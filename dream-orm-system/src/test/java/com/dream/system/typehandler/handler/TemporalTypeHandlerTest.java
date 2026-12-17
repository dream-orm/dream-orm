package com.dream.system.typehandler.handler;

import org.junit.Test;

import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.sql.Date;
import java.sql.ResultSet;
import java.sql.Time;
import java.sql.Timestamp;
import java.sql.Types;
import java.time.Instant;
import java.time.LocalDate;
import java.time.LocalDateTime;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertNull;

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
    }

    @Test
    public void testSqlDate() throws Exception {
        SqlDateTypeHandler handler = new SqlDateTypeHandler();
        Timestamp zero = new Timestamp(0L);
        ResultSet sqlNull = resultSet("getTimestamp", zero, true);
        assertNull(handler.getResult(sqlNull, 1, Types.DATE));
        assertNull(handler.getResult(sqlNull, "day", Types.DATE));
        ResultSet epoch = resultSet("getTimestamp", zero, false);
        assertEquals(0L, handler.getResult(epoch, 1, Types.DATE).getTime());
        assertEquals(0L, handler.getResult(epoch, "day", Types.DATE).getTime());
    }

    @Test
    public void testUtilDate() throws Exception {
        UtilDateTypeHandler handler = new UtilDateTypeHandler();
        Timestamp zero = new Timestamp(0L);
        ResultSet sqlNull = resultSet("getTimestamp", zero, true);
        assertNull(handler.getResult(sqlNull, 1, Types.DATE));
        assertNull(handler.getResult(sqlNull, "day", Types.DATE));
        ResultSet epoch = resultSet("getTimestamp", zero, false);
        assertEquals(0L, handler.getResult(epoch, 1, Types.DATE).getTime());
        assertEquals(0L, handler.getResult(epoch, "day", Types.DATE).getTime());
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
}
