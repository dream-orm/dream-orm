package com.dream.tests.template.validate;

import com.dream.template.validate.*;
import org.junit.jupiter.api.Test;

import java.math.BigDecimal;
import java.util.Arrays;
import java.util.Collections;
import java.util.HashMap;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

class BuiltInValidatorsTest {

    @Test
    void nullValidatorsHaveComplementarySemantics() {
        NotNullValidator notNull = new NotNullValidator();
        NullValidator mustBeNull = new NullValidator();
        Map<String, Object> failure = message("required");

        assertEquals("required", notNull.validate(null, failure));
        assertNull(notNull.validate("value", failure));
        assertNull(mustBeNull.validate(null, failure));
        assertEquals("required", mustBeNull.validate("value", failure));
    }

    @Test
    void booleanValidatorsRejectTheOppositeValueButAllowNull() {
        Map<String, Object> failure = message("wrong boolean");

        assertEquals("wrong boolean", new AssertTrueValidator().validate(false, failure));
        assertNull(new AssertTrueValidator().validate(true, failure));
        assertNull(new AssertTrueValidator().validate(null, failure));

        assertEquals("wrong boolean", new AssertFalseValidator().validate(true, failure));
        assertNull(new AssertFalseValidator().validate(false, failure));
        assertNull(new AssertFalseValidator().validate(null, failure));
    }

    @Test
    void notBlankRejectsNullEmptyAndWhitespaceOnlyStrings() {
        NotBlankValidator validator = new NotBlankValidator();
        Map<String, Object> failure = message("blank");

        assertEquals("blank", validator.validate(null, failure));
        assertEquals("blank", validator.validate("", failure));
        assertEquals("blank", validator.validate(" \t\r\n", failure));
        assertNull(validator.validate(" value ", failure));
    }

    @Test
    void stringLengthChecksInclusiveBoundsAndReportsWrongTypes() {
        LengthValidator validator = new LengthValidator();
        Map<String, Object> failure = bounds("length", 2, 4);

        assertNull(validator.validate(null, failure));
        assertEquals("length", validator.validate("a", failure));
        assertNull(validator.validate("ab", failure));
        assertNull(validator.validate("abcd", failure));
        assertEquals("length", validator.validate("abcde", failure));
        assertEquals("java.lang.Integer必须是字符串类型", validator.validate(12, failure));
    }

    @Test
    void collectionSizeChecksInclusiveBoundsForCollectionsAndMaps() {
        SizeValidator validator = new SizeValidator();
        Map<String, Object> failure = bounds("size", 1, 2);

        assertEquals("size", validator.validate(Collections.emptyList(), failure));
        assertNull(validator.validate(Collections.singletonList("a"), failure));
        assertEquals("size", validator.validate(Arrays.asList("a", "b", "c"), failure));
        assertNull(validator.validate(Collections.singletonMap("key", "value"), failure));
        assertEquals("java.lang.String必须是集合或者map", validator.validate("value", failure));
        assertNull(validator.validate(null, failure));
    }

    @Test
    void numericBoundValidatorsUseInclusiveLimits() {
        Map<String, Object> minParams = new HashMap<>();
        minParams.put("value", 1.5D);
        minParams.put("msg", "min");
        Map<String, Object> maxParams = new HashMap<>();
        maxParams.put("value", 9.5D);
        maxParams.put("msg", "max");
        Map<String, Object> rangeParams = new HashMap<>();
        rangeParams.put("min", 1.5D);
        rangeParams.put("max", 9.5D);
        rangeParams.put("msg", "range");

        assertEquals("min", new MinValidator().validate(1.4D, minParams));
        assertNull(new MinValidator().validate(1.5D, minParams));
        assertNull(new MaxValidator().validate(9.5D, maxParams));
        assertEquals("max", new MaxValidator().validate(9.6D, maxParams));
        assertEquals("range", new RangeValidator().validate(1.4D, rangeParams));
        assertNull(new RangeValidator().validate(1.5D, rangeParams));
        assertNull(new RangeValidator().validate(9.5D, rangeParams));
        assertEquals("range", new RangeValidator().validate(9.6D, rangeParams));
    }

    @Test
    void numericBoundValidatorsAcceptEveryNumberTypeWithoutNarrowingToDouble() {
        Map<String, Object> minParams = new HashMap<>();
        minParams.put("value", new BigDecimal("1.5"));
        minParams.put("msg", "min");
        Map<String, Object> maxParams = new HashMap<>();
        maxParams.put("value", 9.5D);
        maxParams.put("msg", "max");
        Map<String, Object> rangeParams = new HashMap<>();
        rangeParams.put("min", 1.5D);
        rangeParams.put("max", new BigDecimal("9.5"));
        rangeParams.put("msg", "range");

        assertNull(new MinValidator().validate(Integer.valueOf(2), minParams));
        assertNull(new MinValidator().validate(Long.valueOf(2L), minParams));
        assertNull(new MinValidator().validate(new BigDecimal("1.50"), minParams));
        assertEquals("min", new MinValidator().validate(BigDecimal.ONE, minParams));

        assertNull(new MaxValidator().validate(Integer.valueOf(9), maxParams));
        assertNull(new MaxValidator().validate(Long.valueOf(9L), maxParams));
        assertEquals("max", new MaxValidator().validate(new BigDecimal("9.51"), maxParams));

        assertNull(new RangeValidator().validate(2, rangeParams));
        assertNull(new RangeValidator().validate(2L, rangeParams));
        assertNull(new RangeValidator().validate(new BigDecimal("1.500"), rangeParams));
        assertNull(new RangeValidator().validate(9.5F, rangeParams));
        assertEquals("range", new RangeValidator().validate(new BigDecimal("1.49"), rangeParams));
        assertEquals("range", new RangeValidator().validate(new BigDecimal("9.51"), rangeParams));
    }

    @Test
    void patternUsesWholeStringMatchingAndAllowsNull() {
        PatternValidator validator = new PatternValidator();
        Map<String, Object> params = new HashMap<>();
        params.put("regex", "[A-Z]{3}-\\d{2}");
        params.put("msg", "pattern");

        assertNull(validator.validate(null, params));
        assertNull(validator.validate("ABC-12", params));
        assertEquals("pattern", validator.validate("xABC-12", params));
        assertEquals("pattern", validator.validate("ABC-12x", params));
    }

    private Map<String, Object> message(String message) {
        Map<String, Object> params = new HashMap<>();
        params.put("msg", message);
        return params;
    }

    private Map<String, Object> bounds(String message, int min, int max) {
        Map<String, Object> params = message(message);
        params.put("min", min);
        params.put("max", max);
        return params;
    }
}
