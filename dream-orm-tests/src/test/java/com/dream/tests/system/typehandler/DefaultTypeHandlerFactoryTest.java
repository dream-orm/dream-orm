package com.dream.tests.system.typehandler;

import com.dream.system.typehandler.TypeHandlerNotFoundException;
import com.dream.system.typehandler.factory.DefaultTypeHandlerFactory;
import com.dream.system.typehandler.handler.*;
import com.dream.system.typehandler.util.TypeUtil;
import com.dream.system.typehandler.wrapper.TypeHandlerWrapper;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.math.BigInteger;
import java.sql.Clob;
import java.sql.NClob;
import java.sql.Types;
import java.time.*;
import java.util.HashSet;
import java.util.Set;
import java.util.UUID;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

/**
 * 默认类型处理器工厂测试。
 * 验证内置 Java/JDBC 类型选择、自定义处理器覆盖、NULL 兜底和枚举处理。
 */
class DefaultTypeHandlerFactoryTest {
    private final DefaultTypeHandlerFactory factory = new DefaultTypeHandlerFactory();

    private static Stream<Arguments> registeredTypes() {
        return Stream.of(
                arguments(String.class, Types.VARCHAR, StringTypeHandler.class),
                arguments(Integer.class, Types.INTEGER, IntegerTypeHandler.class),
                arguments(Long.class, Types.BIGINT, LongTypeHandler.class),
                arguments(Boolean.class, Types.BOOLEAN, BooleanTypeHandler.class),
                arguments(Float.class, Types.FLOAT, FloatTypeHandler.class),
                arguments(Double.class, Types.DOUBLE, DoubleTypeHandler.class),
                arguments(BigDecimal.class, Types.DECIMAL, BigDecimalTypeHandler.class),
                arguments(BigInteger.class, Types.NUMERIC, BigIntegerTypeHandler.class),
                arguments(char.class, Types.CHAR, CharacterTypeHandler.class),
                arguments(Character.class, Types.VARCHAR, CharacterTypeHandler.class),
                arguments(byte[].class, Types.BLOB, BlobTypeHandler.class),
                arguments(Byte[].class, Types.BLOB, BoxedByteArrayTypeHandler.class),
                arguments(String[].class, Types.VARCHAR, StringArrayTypeHandler.class),
                arguments(Long[].class, Types.VARCHAR, LongArrayTypeHandler.class),
                arguments(LocalDate.class, Types.DATE, LocalDateTypeHandler.class),
                arguments(LocalTime.class, Types.TIME, LocalTimeTypeHandler.class),
                arguments(LocalDateTime.class, Types.TIMESTAMP,
                        LocalDateTimeTypeHandler.class),
                arguments(OffsetDateTime.class, Types.TIMESTAMP_WITH_TIMEZONE,
                        OffsetDateTimeTypeHandler.class),
                arguments(ZonedDateTime.class, Types.TIMESTAMP_WITH_TIMEZONE,
                        ZonedDateTimeTypeHandler.class),
                arguments(OffsetTime.class, Types.TIME_WITH_TIMEZONE,
                        OffsetTimeTypeHandler.class),
                arguments(UUID.class, Types.OTHER, UUIDTypeHandler.class),
                arguments(YearMonth.class, Types.VARCHAR,
                        YearMonthTypeHandler.class),
                arguments(Clob.class, Types.CLOB, ClobTypeHandler.class),
                arguments(NClob.class, Types.NCLOB, NClobTypeHandler.class)
        );
    }

    @ParameterizedTest(name = "{0} / {1}")
    @MethodSource("registeredTypes")
    void selectsTheMostSpecificRegisteredHandler(
            Class<?> javaType,
            int jdbcType,
            Class<?> expectedHandler
    ) throws TypeHandlerNotFoundException {
        assertEquals(
                expectedHandler,
                factory.getTypeHandler(javaType, jdbcType).getClass()
        );
    }

    @Test
    void fallsBackToTheJdbcNullRegistrationForACrossDriverType() throws TypeHandlerNotFoundException {
        assertInstanceOf(
                StringTypeHandler.class,
                factory.getTypeHandler(String.class, Types.DATE)
        );
        assertInstanceOf(
                IntegerTypeHandler.class,
                factory.getTypeHandler(int.class, Types.DATE)
        );
        assertInstanceOf(
                BigDecimalTypeHandler.class,
                factory.getTypeHandler(BigDecimal.class, Types.DATE)
        );
    }

    @Test
    void createsEnumHandlersDynamically() throws TypeHandlerNotFoundException {
        assertInstanceOf(
                EnumTypeHandler.class,
                factory.getTypeHandler(State.class, Types.OTHER)
        );
    }

    @Test
    void rejectsTypesWithoutAnyRegistration() {
        TypeHandlerNotFoundException exception = assertThrows(
                TypeHandlerNotFoundException.class,
                () -> factory.getTypeHandler(UnsupportedValue.class, Types.OTHER)
        );

        assertEquals(
                "类型选择器未找到,javaType '" + UnsupportedValue.class.getTypeName()
                        + "',jdbcType 'OTHER'",
                exception.getMessage()
        );
    }

    @Test
    void reportsStableJdbcTypeNamesAndStableHashCodes() {
        assertEquals("INTEGER", TypeUtil.getTypeName(Types.INTEGER));
        assertEquals("VARCHAR", TypeUtil.getTypeName(Types.VARCHAR));
        assertEquals(
                TypeUtil.hash(Integer.class, Types.INTEGER),
                TypeUtil.hash(Integer.class, Types.INTEGER)
        );
    }

    @Test
    void assignsCollisionFreeCodesToCompositeTypeKeys() {
        Set<Integer> codes = new HashSet<>();
        for (int i = 0; i < 50; i++) {
            codes.add(
                    TypeUtil.hash(
                            i % 2 == 0
                                    ? String.class
                                    : Integer.class,
                            Types.OTHER + i
                    )
            );
        }

        assertEquals(50, codes.size());
    }

    @Test
    void wrappersRegisteredAfterConstructionOverrideDefaults()
            throws TypeHandlerNotFoundException {
        DefaultTypeHandlerFactory customFactory =
                new DefaultTypeHandlerFactory() {
                    {
                        wrappers(new TypeHandlerWrapper() {
                            @Override
                            public TypeHandler<?> getTypeHandler() {
                                return new CustomStringTypeHandler();
                            }

                            @Override
                            public Integer[] typeCode() {
                                return new Integer[]{
                                        TypeUtil.hash(String.class, Types.VARCHAR),
                                        TypeUtil.hash(String.class, Types.NULL)
                                };
                            }
                        });
                    }
                };

        assertInstanceOf(
                CustomStringTypeHandler.class,
                customFactory.getTypeHandler(String.class, Types.VARCHAR)
        );
    }

    /**
     * 枚举类型兜底处理测试使用的状态值。
     */
    private enum State {
        READY
    }

    /**
     * 用于验证自定义处理器覆盖内置 String 处理器的空实现。
     */
    private static class CustomStringTypeHandler extends StringTypeHandler {
    }

    /**
     * 没有注册处理器且不属于枚举的测试类型。
     */
    private static class UnsupportedValue {
    }
}
