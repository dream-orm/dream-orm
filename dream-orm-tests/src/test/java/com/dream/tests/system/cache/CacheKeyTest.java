package com.dream.tests.system.cache;

import com.dream.system.cache.CacheKey;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class CacheKeyTest {

    @Test
    void keysWithTheSameOrderedValuesAreEqual() {
        CacheKey first = key(1, "user", null);
        CacheKey second = key(1, "user", null);

        assertEquals(first, second);
        assertEquals(first.hashCode(), second.hashCode());
        assertEquals(first.toString(), second.toString());
        assertTrue(first.equals(first));
    }

    @Test
    void orderAndValueCountArePartOfTheKey() {
        assertNotEquals(key(1, "user"), key("user", 1));
        assertNotEquals(key(1, "user"), key(1, "user", null));
        assertFalse(key().equals("not-a-key"));
    }

    @Test
    void cloneOwnsAnIndependentUpdateList() {
        CacheKey original = key(1, "user");
        CacheKey clone = original.clone();

        clone.update("tenant");

        assertNotSame(original, clone);
        assertNotEquals(original, clone);
        assertEquals(original, key(1, "user"));
    }

    private CacheKey key(Object... values) {
        CacheKey key = new CacheKey();
        key.update(values);
        return key;
    }
}
