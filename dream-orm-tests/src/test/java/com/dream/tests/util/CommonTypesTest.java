package com.dream.tests.util;

import com.dream.util.common.LowHashMap;
import com.dream.util.common.LowHashSet;
import com.dream.util.common.ObjectUtil;
import org.junit.jupiter.api.Test;

import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;

class CommonTypesTest {

    @Test
    void treatsNullAndEmptyContainersAsEmpty() {
        assertTrue(ObjectUtil.isNull((String) null));
        assertTrue(ObjectUtil.isNull(""));
        assertTrue(ObjectUtil.isNull(" \t\r\n"));
        assertFalse(ObjectUtil.isNull(" dream "));
        assertTrue(ObjectUtil.isNull((Map) null));
        assertTrue(ObjectUtil.isNull(Collections.emptyMap()));
        assertFalse(ObjectUtil.isNull(Collections.singletonMap("key", "value")));
        assertTrue(ObjectUtil.isNull((List) null));
        assertTrue(ObjectUtil.isNull(Collections.emptyList()));
        assertTrue(ObjectUtil.isNull((Object[]) null));
        assertTrue(ObjectUtil.isNull(new String[0]));
    }

    @Test
    void mergesArraysAndSkipsNullSources() {
        List<String> merged = ObjectUtil.merge(
                new String[]{"a", "b"},
                null,
                new String[0],
                new String[]{"c"}
        );

        assertEquals(Arrays.asList("a", "b", "c"), merged);
        assertEquals(0, ObjectUtil.merge((String[][]) null).size());
    }

    @Test
    void hashesArgumentsInOrder() {
        assertEquals(ObjectUtil.hash("a", 1, null), ObjectUtil.hash("a", 1, null));
        assertEquals(
                Arrays.hashCode(new Object[]{"a", 1, null}),
                ObjectUtil.hash("a", 1, null)
        );
    }

    @Test
    void lowCaseMapUsesCaseInsensitiveEnglishKeys() {
        LowHashMap<Integer> map = new LowHashMap<>();

        assertNull(map.put("UserName", 1));
        assertEquals(Integer.valueOf(1), map.put("USERNAME", 2));

        assertEquals(Integer.valueOf(2), map.get("username"));
        assertTrue(map.containsKey("UsErNaMe"));
        assertNull(map.get(1));
        assertFalse(map.containsKey(1));

        map.putAll(Collections.singletonMap("DisplayName", 3));
        assertEquals(Integer.valueOf(3), map.get("displayname"));
        assertEquals(Integer.valueOf(3), map.getOrDefault("DISPLAYNAME", 0));
        assertEquals(Integer.valueOf(3), map.putIfAbsent("displayname", 4));
        assertEquals(Integer.valueOf(4), map.compute("DISPLAYNAME", (key, value) -> 4));
        assertTrue(map.remove("displayname", 4));
        assertFalse(map.containsKey("DISPLAYNAME"));
        assertEquals(Integer.valueOf(9), map.getOrDefault(1, 9));

        assertNull(map.put(null, 5));
        assertEquals(Integer.valueOf(5), map.get(null));
        assertTrue(map.containsKey(null));
        assertEquals(Integer.valueOf(5), map.getOrDefault(null, 0));
        assertTrue(map.remove(null, 5));
        assertFalse(map.containsKey(null));
    }

    @Test
    void lowCaseSetNormalizesItsContents() {
        LowHashSet set = new LowHashSet(Arrays.asList("Alpha", "BETA", "alpha"));

        assertEquals(2, set.size());
        assertTrue(set.contains("ALPHA"));
        assertTrue(set.contains("beta"));
        assertFalse(set.contains(1));
        assertFalse(set.add("Alpha"));
    }
}
