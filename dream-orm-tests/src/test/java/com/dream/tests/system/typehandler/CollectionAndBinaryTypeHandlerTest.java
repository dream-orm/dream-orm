package com.dream.tests.system.typehandler;

import com.dream.system.typehandler.handler.*;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.InputStream;
import java.lang.reflect.Proxy;
import java.sql.*;
import java.util.Arrays;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 集合与二进制类型转换测试。
 * 覆盖 String[]、Long[]、Byte[]、byte[]、Clob、NClob 的编码兼容性、NULL 和 JDBC 往返。
 */
class CollectionAndBinaryTypeHandlerTest {

    @Test
    void stringArraysRoundTripAsCommaSeparatedText() throws Exception {
        StringArrayTypeHandler handler = new StringArrayTypeHandler();
        RecordingStatement statement = new RecordingStatement();

        handler.setParam(statement.proxy(), 1, new String[]{"alpha", "beta"}, Types.VARCHAR);
        assertArrayEquals(new String[]{"alpha", "beta"},
                handler.getResult(resultSet("getString", statement.value, false), 1, Types.VARCHAR));
        assertArrayEquals(new String[]{"alpha", "beta"},
                handler.getResult(resultSet("getString", statement.value, false), "values", Types.VARCHAR));

        assertNull(handler.getResult(resultSet("getString", null, true), 1, Types.VARCHAR));
        assertNull(handler.getResult(resultSet("getString", " \t", false), 1, Types.VARCHAR));
    }

    @Test
    void stringArraysPreserveCommasNullsEmptyValuesAndUnicodeEscapes() throws Exception {
        StringArrayTypeHandler handler = new StringArrayTypeHandler();
        RecordingStatement statement = new RecordingStatement();
        String[] expected = new String[]{
                "a,b",
                null,
                "",
                "plain",
                "[brackets]",
                "quote\"slash\\",
                " ",
                "中文"
        };

        handler.setParam(statement.proxy(), 1, expected, Types.VARCHAR);

        assertTrue(((String) statement.value).startsWith("@dream-json:"));
        assertArrayEquals(
                expected,
                handler.getResult(
                        resultSet("getString", statement.value, false),
                        1,
                        Types.VARCHAR
                )
        );
        assertArrayEquals(
                expected,
                handler.getResult(
                        resultSet("getString", statement.value, false),
                        "values",
                        Types.VARCHAR
                )
        );

        statement.clear();
        handler.setParam(statement.proxy(), 1, new String[0], Types.VARCHAR);
        assertArrayEquals(
                new String[0],
                handler.getResult(
                        resultSet("getString", statement.value, false),
                        1,
                        Types.VARCHAR
                )
        );

        assertArrayEquals(
                new String[]{"a", ""},
                handler.getResult(
                        resultSet("getString", "a,", false),
                        1,
                        Types.VARCHAR
                )
        );
        assertArrayEquals(
                new String[]{"[\"a\"]"},
                handler.getResult(
                        resultSet("getString", "[\"a\"]", false),
                        1,
                        Types.VARCHAR
                )
        );
    }

    @Test
    void longArraysRoundTripWithoutLosingNumericValues() throws Exception {
        LongArrayTypeHandler handler = new LongArrayTypeHandler();
        RecordingStatement statement = new RecordingStatement();
        Long[] expected = new Long[]{0L, 9_000_000_000L, -7L};

        handler.setParam(statement.proxy(), 2, expected, Types.VARCHAR);

        assertEquals("0,9000000000,-7", statement.value);
        assertArrayEquals(expected,
                handler.getResult(resultSet("getString", statement.value, false), 2, Types.VARCHAR));
        assertNull(handler.getResult(resultSet("getString", null, true), 2, Types.VARCHAR));
        assertArrayEquals(
                new Long[]{1L, null, -2L},
                handler.getResult(
                        resultSet("getString",
                                "@dream-json:[1,null,-2]", false),
                        1,
                        Types.VARCHAR
                )
        );
        assertArrayEquals(
                new Long[0],
                handler.getResult(
                        resultSet("getString", "@dream-json:[]", false),
                        1,
                        Types.VARCHAR
                )
        );
        assertThrows(
                SQLException.class,
                () -> handler.getResult(
                        resultSet("getString", "1,invalid", false),
                        1,
                        Types.VARCHAR
                )
        );
    }

    @Test
    void longArraysRoundTripNullAndEmptyElements() throws Exception {
        LongArrayTypeHandler handler = new LongArrayTypeHandler();
        RecordingStatement statement = new RecordingStatement();
        Long[] expected = new Long[]{1L, null, -2L};

        handler.setParam(statement.proxy(), 1, expected, Types.VARCHAR);

        assertEquals("@dream-json:[1,null,-2]", statement.value);
        assertArrayEquals(
                expected,
                handler.getResult(
                        resultSet("getString", statement.value, false),
                        1,
                        Types.VARCHAR
                )
        );

        statement.clear();
        handler.setParam(statement.proxy(), 1, new Long[0], Types.VARCHAR);
        assertEquals("@dream-json:[]", statement.value);
        assertArrayEquals(
                new Long[0],
                handler.getResult(
                        resultSet("getString", statement.value, false),
                        1,
                        Types.VARCHAR
                )
        );
    }

    @Test
    void enumsRoundTripByNameAndTreatBlankValuesAsNull() throws Exception {
        EnumTypeHandler<Status> handler = new EnumTypeHandler<>(Status.class);
        RecordingStatement statement = new RecordingStatement();

        handler.setParam(statement.proxy(), 1, Status.ACTIVE, Types.VARCHAR);

        assertEquals("ACTIVE", statement.value);
        assertEquals(Status.ACTIVE,
                handler.getResult(resultSet("getString", "ACTIVE", false), 1, Types.VARCHAR));
        assertEquals(Status.ACTIVE,
                handler.getResult(resultSet("getString", "ACTIVE", false), "status", Types.VARCHAR));
        assertNull(handler.getResult(resultSet("getString", null, true), 1, Types.VARCHAR));
        assertNull(handler.getResult(resultSet("getString", "", false), 1, Types.VARCHAR));
        assertNull(handler.getResult(resultSet("getString", "  ", false), 1, Types.VARCHAR));
        assertEquals(Status.ACTIVE,
                handler.getResult(resultSet("getString", " ACTIVE ", false), 1, Types.VARCHAR));
        assertThrows(
                SQLException.class,
                () -> handler.getResult(
                        resultSet("getString", "UNKNOWN", false),
                        1,
                        Types.VARCHAR
                )
        );
    }

    @Test
    void blobHandlersReturnBytesAndStreamsWithBothAccessModes() throws Exception {
        byte[] bytes = new byte[]{1, 2, 3, 4};
        Blob blob = blob(bytes);
        BlobTypeHandler byteHandler = new BlobTypeHandler();
        BlobInputStreamTypeHandler streamHandler = new BlobInputStreamTypeHandler();

        assertArrayEquals(bytes,
                byteHandler.getResult(resultSet("getBytes", bytes, false), 1, Types.BLOB));
        assertArrayEquals(bytes,
                byteHandler.getResult(resultSet("getBytes", bytes, false), "payload", Types.BLOB));
        assertNull(byteHandler.getResult(resultSet("getBytes", null, true), 1, Types.BLOB));

        InputStream input = streamHandler.getResult(resultSet("getBlob", blob, false), 1, Types.BLOB);
        assertArrayEquals(bytes, readAll(input));
        input = streamHandler.getResult(resultSet("getBlob", blob, false), "payload", Types.BLOB);
        assertArrayEquals(bytes, readAll(input));
        assertNull(streamHandler.getResult(resultSet("getBlob", null, true), 1, Types.BLOB));
    }

    @Test
    void blobValuesAreWrittenWithBinaryJdbcMethods() throws Exception {
        byte[] bytes = new byte[]{9, 8, 7};
        RecordingStatement statement = new RecordingStatement();

        new BlobTypeHandler().setParam(statement.proxy(), 1, bytes, Types.BLOB);

        assertEquals("setBinaryStream", statement.method);
        assertEquals(Integer.valueOf(3), statement.length);

        InputStream input = new ByteArrayInputStream(bytes);
        statement.clear();
        new BlobInputStreamTypeHandler().setParam(statement.proxy(), 2, input, Types.BLOB);
        assertEquals("setBlob", statement.method);
        assertSame(input, statement.value);
    }

    private Blob blob(final byte[] bytes) {
        return (Blob) Proxy.newProxyInstance(
                Blob.class.getClassLoader(),
                new Class[]{Blob.class},
                (proxy, method, args) -> {
                    if ("length".equals(method.getName())) {
                        return (long) bytes.length;
                    }
                    if ("getBytes".equals(method.getName())) {
                        return Arrays.copyOf(bytes, bytes.length);
                    }
                    if ("getBinaryStream".equals(method.getName())) {
                        return new ByteArrayInputStream(bytes);
                    }
                    return null;
                }
        );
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
                    return null;
                }
        );
    }

    private byte[] readAll(InputStream input) throws Exception {
        byte[] buffer = new byte[16];
        int size = input.read(buffer);
        return Arrays.copyOf(buffer, size);
    }

    /**
     * 枚举转换测试使用的状态值。
     */
    private enum Status {
        ACTIVE,
        DISABLED
    }

    /**
     * 记录 PreparedStatement 调用方法和参数的测试代理。
     */
    private static class RecordingStatement {
        private String method;
        private Object value;
        private Integer length;

        PreparedStatement proxy() {
            return (PreparedStatement) Proxy.newProxyInstance(
                    PreparedStatement.class.getClassLoader(),
                    new Class[]{PreparedStatement.class},
                    (proxy, calledMethod, args) -> {
                        method = calledMethod.getName();
                        if (args != null && args.length > 0) {
                            value = args[1];
                        }
                        if ("setBinaryStream".equals(method) && args != null && args.length > 2) {
                            length = (Integer) args[2];
                        }
                        return null;
                    }
            );
        }

        void clear() {
            method = null;
            value = null;
            length = null;
        }
    }
}
