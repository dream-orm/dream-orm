package com.dream.tests.template.wrap;

import com.dream.template.wrap.DefaultWrapper;
import com.dream.util.exception.DreamRunTimeException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.MethodSource;

import java.util.Date;
import java.util.stream.Stream;

import static org.junit.jupiter.api.Assertions.*;
import static org.junit.jupiter.params.provider.Arguments.arguments;

class DefaultWrapperTest {

    private static Stream<Arguments> supportedDefaults() {
        return Stream.of(
                arguments(String.class, "dream", "dream"),
                arguments(Integer.class, "42", 42),
                arguments(int.class, "42", 42),
                arguments(Long.class, "9000000000", 9_000_000_000L),
                arguments(Short.class, "12", (short) 12),
                arguments(Byte.class, "-7", (byte) -7),
                arguments(Float.class, "3.5", 3.5F),
                arguments(Double.class, "6.25", 6.25D),
                arguments(Boolean.class, "true", true),
                arguments(Character.class, "梦", '梦'),
                arguments(Size.class, "LARGE", Size.LARGE)
        );
    }

    @ParameterizedTest(name = "{0}")
    @MethodSource("supportedDefaults")
    void parsesDefaultValueForFieldType(Class<?> fieldType, String defaultValue, Object expectedValue) {
        DefaultWrapper wrapper = new DefaultWrapper();

        wrapper.init(fieldType, defaultValue);

        assertEquals(expectedValue, wrapper.wrap(null));
    }

    @Test
    void keepsAnExplicitValueInsteadOfUsingTheDefault() {
        DefaultWrapper wrapper = new DefaultWrapper();
        wrapper.init(Integer.class, "42");

        assertEquals(Integer.valueOf(7), wrapper.wrap(7));
    }

    @Test
    void leavesTheDefaultUnsetForAnEmptyConfiguration() {
        DefaultWrapper wrapper = new DefaultWrapper();
        wrapper.init(Integer.class, "");

        assertNull(wrapper.wrap(null));
    }

    @Test
    void leavesTheDefaultUnsetWhenNoConfigurationWasProvided() {
        DefaultWrapper wrapper = new DefaultWrapper();

        wrapper.init(Integer.class, null);

        assertNull(wrapper.wrap(null));
    }

    @Test
    void rejectsAnUnsupportedFieldType() {
        DefaultWrapper wrapper = new DefaultWrapper();

        DreamRunTimeException exception = assertThrows(
                DreamRunTimeException.class,
                () -> wrapper.init(Date.class, "2026-12-17")
        );

        assertEquals("参数类型:'java.util.Date'不支持", exception.getMessage());
    }

    private enum Size {
        SMALL,
        LARGE
    }
}
