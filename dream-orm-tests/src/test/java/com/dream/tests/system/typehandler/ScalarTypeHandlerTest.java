package com.dream.tests.system.typehandler;

import com.dream.system.typehandler.handler.*;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Proxy;
import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Types;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 标量类型转换测试。
 * 覆盖 BigInteger、Character、UUID、Byte[] 等类型的合法值、NULL 和非法输入处理。
 */
class ScalarTypeHandlerTest {

    @Test
    void readsEveryBuiltInScalarTypeByIndexAndColumnName() throws Exception {
        assertRead(new StringTypeHandler(), "getString", "dream", false, "dream");
        assertRead(new IntegerTypeHandler(), "getInt", 0, false, 0);
        assertRead(new IntegerTypeHandler(), "getInt", 0, true, null);
        assertRead(new IntegerTypeHandler(), "getInt", 42, false, 42);
        assertRead(new LongTypeHandler(), "getLong", 9_000_000_000L, false, 9_000_000_000L);
        assertRead(new ShortTypeHandler(), "getShort", (short) 12, false, (short) 12);
        assertRead(new ByteTypeHandler(), "getByte", (byte) 7, false, (byte) 7);
        assertRead(new DoubleTypeHandler(), "getDouble", 1.25D, false, 1.25D);
        assertRead(new FloatTypeHandler(), "getFloat", 2.5F, false, 2.5F);
        assertRead(new BooleanTypeHandler(), "getBoolean", false, false, false);
        assertRead(new BooleanTypeHandler(), "getBoolean", false, true, null);
        assertRead(new BooleanTypeHandler(), "getBoolean", true, false, true);
        assertRead(new BigDecimalTypeHandler(), "getBigDecimal",
                new BigDecimal("12.34"), false, new BigDecimal("12.34"));
        assertRead(new BigIntegerTypeHandler(), "getBigDecimal",
                new BigDecimal("12345678901234567890"), false,
                new BigInteger("12345678901234567890"));
        assertRead(new CharacterTypeHandler(), "getString", "A", false, 'A');
        UUID uuid = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        assertRead(new UUIDTypeHandler(), "getObject", uuid, false, uuid);
        assertRead(new ObjectTypeHandler(), "getObject", Collections.singletonMap("key", "value"),
                false, Collections.singletonMap("key", "value"));
        assertRead(new StringTypeHandler(), "getString", null, true, null);
    }

    @Test
    void writesNonNullValuesWithTheConcreteJdbcMethod() throws Exception {
        assertWrite(new StringTypeHandler(), "dream", "setString", 1, "dream");
        assertWrite(new IntegerTypeHandler(), 42, "setInt", 1, 42);
        assertWrite(new LongTypeHandler(), 9_000_000_000L, "setLong", 1, 9_000_000_000L);
        assertWrite(new ShortTypeHandler(), (short) 12, "setShort", 1, (short) 12);
        assertWrite(new ByteTypeHandler(), (byte) 7, "setByte", 1, (byte) 7);
        assertWrite(new DoubleTypeHandler(), 1.25D, "setDouble", 1, 1.25D);
        assertWrite(new FloatTypeHandler(), 2.5F, "setFloat", 1, 2.5F);
        assertWrite(new BooleanTypeHandler(), true, "setBoolean", 1, true);
        assertWrite(new CharacterTypeHandler(), 'A', "setString", 1, "A");
        assertWrite(new BigIntegerTypeHandler(), new BigInteger("12345678901234567890"),
                "setBigDecimal", 1, new BigDecimal("12345678901234567890"));
        UUID uuid = UUID.fromString("123e4567-e89b-12d3-a456-426614174000");
        assertWrite(new UUIDTypeHandler(), uuid, "setObject", 1, uuid);
    }

    @Test
    void boxedByteArraysAreConvertedWithoutUnsafeGenericCasts() throws Exception {
        RecordingStatement statement = new RecordingStatement();
        BoxedByteArrayTypeHandler handler = new BoxedByteArrayTypeHandler();

        handler.setParam(
                statement.proxy(),
                1,
                new Byte[]{1, 2, 3},
                Types.BLOB
        );

        assertEquals("setBytes", statement.lastMethod);
        assertArrayEquals(
                new byte[]{1, 2, 3},
                (byte[]) statement.lastArguments().get(1)
        );
        assertThrows(
                SQLException.class,
                () -> handler.setParam(
                        statement.proxy(),
                        1,
                        new Byte[]{1, null},
                        Types.BLOB
                )
        );
        assertArrayEquals(
                new Byte[]{4, 5},
                handler.getResult(
                        resultSet("getBytes", new byte[]{4, 5}, false),
                        1,
                        Types.BLOB
                )
        );
    }

    @Test
    void nullParametersUseTheConfiguredOrHandlerSpecificJdbcType() throws Exception {
        RecordingStatement statement = new RecordingStatement();
        new StringTypeHandler().setParam(statement.proxy(), 3, null, Types.NULL);

        assertEquals("setNull", statement.lastMethod);
        assertEquals(Arrays.<Object>asList(3, Types.VARCHAR), statement.lastArguments());

        statement.clear();
        new IntegerTypeHandler().setParam(statement.proxy(), 4, null, Types.OTHER);

        assertEquals("setNull", statement.lastMethod);
        assertEquals(Arrays.<Object>asList(4, Types.OTHER), statement.lastArguments());
    }

    private void assertRead(
            TypeHandler<?> handler,
            String getter,
            Object returned,
            boolean wasNull,
            Object expected
    ) throws Exception {
        ResultSet resultSet = resultSet(getter, returned, wasNull);
        assertEquals(expected, handler.getResult(resultSet, 1, Types.OTHER));
        assertEquals(expected, handler.getResult(resultSet, "column", Types.OTHER));
    }

    private void assertWrite(TypeHandler handler, Object value, String expectedMethod, int index, Object expected)
            throws Exception {
        RecordingStatement statement = new RecordingStatement();

        handler.setParam(statement.proxy(), index, value, Types.OTHER);

        assertEquals(expectedMethod, statement.lastMethod);
        assertEquals(Arrays.asList(index, expected), statement.lastArguments());
    }

    private ResultSet resultSet(final String getter, final Object value, final boolean wasNull) {
        return (ResultSet) Proxy.newProxyInstance(
                ResultSet.class.getClassLoader(),
                new Class[]{ResultSet.class},
                (proxy, method, args) -> {
                    if ("wasNull".equals(method.getName())) {
                        return wasNull;
                    }
                    if (getter.equals(method.getName())) {
                        return value;
                    }
                    return primitiveDefault(method.getReturnType());
                }
        );
    }

    private Object primitiveDefault(Class<?> returnType) {
        if (returnType == boolean.class) {
            return false;
        }
        if (returnType == int.class) {
            return 0;
        }
        if (returnType == long.class) {
            return 0L;
        }
        if (returnType == double.class) {
            return 0D;
        }
        if (returnType == float.class) {
            return 0F;
        }
        if (returnType == short.class) {
            return (short) 0;
        }
        if (returnType == byte.class) {
            return (byte) 0;
        }
        return null;
    }

    /**
     * 记录 PreparedStatement 最后一次调用方法及参数的测试代理。
     */
    private static class RecordingStatement {
        private String lastMethod;
        private List<Object> lastArguments;

        PreparedStatement proxy() {
            return (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(),
                    new Class[]{PreparedStatement.class},
                    (proxy, method, args) -> {
                        lastMethod = method.getName();
                        lastArguments = args == null ? new ArrayList<>() : Arrays.asList(args);
                        return null;
                    }
            );
        }

        void clear() {
            lastMethod = null;
            lastArguments = null;
        }

        List<Object> lastArguments() {
            return lastArguments;
        }

        @SuppressWarnings("unused")
        boolean wasCalled() {
            return lastMethod != null;
        }
    }
}
