package com.dream.tests.system.typehandler;

import com.dream.system.typehandler.TypeHandlerNotFoundException;
import com.dream.system.typehandler.factory.DefaultTypeHandlerFactory;
import com.dream.system.typehandler.handler.*;
import com.dream.system.typehandler.util.TypeUtil;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.math.BigDecimal;
import java.sql.Types;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class DefaultTypeHandlerFactoryTest {
    private final DefaultTypeHandlerFactory factory = new DefaultTypeHandlerFactory();

    private static Stream<Arguments> registeredTypes() {
        return Stream.of(
                arguments(String.class, Types.VARCHAR, StringTypeHandler.class),
                arguments(Integer.class, Types.INTEGER, IntegerTypeHandler.class),
                arguments(BigDecimal.class, Types.DECIMAL, BigDecimalTypeHandler.class),
                arguments(String[].class, Types.VARCHAR, StringArrayTypeHandler.class)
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

    private enum State {
        READY
    }

    private static class UnsupportedValue {
    }
}
