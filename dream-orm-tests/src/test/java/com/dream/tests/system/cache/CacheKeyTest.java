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
    void hashCollisionsStillCompareOriginalValues() {
        CacheKey first = key(new CollidingValue(1));
        CacheKey second = key(new CollidingValue(2));

        assertNotEquals(first, second);
    }

    @Test
    void arraysUseValueEqualityAndUnambiguousStringKeys() {
        assertEquals(
                key((Object) new String[]{"a", "b"}),
                key((Object) new String[]{"a", "b"})
        );
        assertNotEquals(
                key("a:b", "c").toKeyString(),
                key("a", "b:c").toKeyString()
        );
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

    private static final class CollidingValue {
        private final int value;

        private CollidingValue(int value) {
            this.value = value;
        }

        @Override
        public boolean equals(Object object) {
            return object instanceof CollidingValue
                    && value == ((CollidingValue) object).value;
        }

        @Override
        public int hashCode() {
            return 1;
        }
    }
}
