package com.dream.tests.drive;

import com.dream.drive.cache.CacheStore;
import com.dream.drive.cache.VersionCache;
import com.dream.system.cache.CacheKey;
import com.dream.system.config.MappedParam;
import com.dream.system.config.MappedStatement;
import com.dream.system.config.MethodInfo;
import com.dream.util.exception.DreamRunTimeException;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class VersionCacheTest {

    @Test
    void validatesItsDependencies() {
        DreamRunTimeException store = assertThrows(
                DreamRunTimeException.class,
                () -> new VersionCache(null)
        );
        DreamRunTimeException filter = assertThrows(
                DreamRunTimeException.class,
                () -> new VersionCache(new MemoryStore(), null)
        );

        assertEquals("CacheStore不能为空", store.getMessage());
        assertEquals("cacheFilter不能为空", filter.getMessage());
    }

    @Test
    void onlyCachesStatementsWithAKeyTablesAndAnAcceptingFilter() {
        MemoryStore store = new MemoryStore();
        VersionCache cache = new VersionCache(store, statement -> statement.getSql().startsWith("select"));
        MappedStatement cacheable = statement(
                tables("account", "profile"),
                7,
                "select * from account"
        );

        assertTrue(cache.cache(cacheable));

        MappedStatement update = statement(tables("account"), 7, "update account set name=?");
        assertFalse(cache.cache(update));
        assertFalse(new VersionCache(store).cache(new MappedStatement.Builder()
                .methodInfo(new MethodInfo())
                .tableSet(Collections.singleton("account"))
                .sql("select 1")
                .build()));
        assertFalse(new VersionCache(store).cache(statement(
                tables(),
                7,
                "select 1"
        )));
    }

    @Test
    void cacheKeysDoNotDependOnTableIterationOrder() {
        MemoryStore store = new MemoryStore();
        store.increment("~ver:account");
        store.increment("~ver:profile");
        store.increment("~ver:profile");
        VersionCache cache = new VersionCache(store);
        Set<String> firstOrder = new LinkedHashSet<>(Arrays.asList("profile", "account"));
        Set<String> secondOrder = new LinkedHashSet<>(Arrays.asList("account", "profile"));
        MappedStatement first = statement(firstOrder, 7, "select 1");
        MappedStatement second = statement(secondOrder, 7, "select 1");

        cache.put(first, "value");

        assertSame("value", cache.get(second));
        assertTrue(first.getUniqueKey().toString().equals(second.getUniqueKey().toString()));
    }

    @Test
    void removingTablesAdvancesVersionsAndInvalidatesOldKeys() {
        MemoryStore store = new MemoryStore();
        VersionCache cache = new VersionCache(store);
        MappedStatement statement = statement(
                tables("account", "profile"),
                7,
                "select * from account join profile"
        );
        cache.put(statement, "old");
        assertSame("old", cache.get(statement));

        cache.remove(statement);

        assertNull(cache.get(statement));
        assertEquals(1L, store.version("~ver:account"));
        assertEquals(1L, store.version("~ver:profile"));
        cache.put(statement, "new");
        assertSame("new", cache.get(statement));
    }

    @Test
    void clearDelegatesToTheStore() {
        MemoryStore store = new MemoryStore();
        VersionCache cache = new VersionCache(store);
        MappedStatement statement = statement(Collections.singleton("account"), 1, "select 1");
        cache.put(statement, "value");

        cache.clear();

        assertNull(cache.get(statement));
        assertEquals(1, store.clearCalls);
    }

    @Test
    void cacheReadsAndWritesDegradeWhenTheStoreFails() {
        VersionCache cache = new VersionCache(new FailingStore());
        MappedStatement statement = statement(Collections.singleton("account"), 1, "select 1");

        cache.put(statement, "value");
        assertNull(cache.get(statement));
        cache.remove(statement);
        cache.clear();
    }

    @Test
    void storeDefaultLongConversionSupportsNumbersStringsAndMissingValues() {
        MemoryStore store = new MemoryStore();
        assertNull(store.get("missing"));
        assertEquals(0L, store.getLong("missing"));

        store.put("number", 12);
        store.put("string", "13");

        assertEquals(12L, store.getLong("number"));
        assertEquals(13L, store.getLong("string"));
    }

    private MappedStatement statement(Set<String> tables, Object value, String sql) {
        CacheKey methodKey = new CacheKey();
        methodKey.update("method");
        return new MappedStatement.Builder()
                .methodInfo(new MethodInfo().setMethodKey(methodKey))
                .tableSet(new LinkedHashSet<>(tables))
                .mappedParamList(Collections.singletonList(new MappedParam().setParamValue(value)))
                .sql(sql)
                .build();
    }

    private Set<String> tables(String... names) {
        return new LinkedHashSet<>(Arrays.asList(names));
    }

    private static class MemoryStore implements CacheStore {
        protected final Map<String, Object> values = new HashMap<>();
        protected int clearCalls;

        @Override
        public void put(String key, Object value) {
            values.put(key, value);
        }

        @Override
        public Object get(String key) {
            return values.get(key);
        }

        @Override
        public long increment(String key) {
            long value = getLong(key) + 1;
            values.put(key, value);
            return value;
        }

        @Override
        public boolean remove(String key) {
            return values.remove(key) != null;
        }

        @Override
        public void clear() {
            clearCalls++;
            values.clear();
        }

        long version(String key) {
            return getLong(key);
        }
    }

    private static class FailingStore implements CacheStore {
        @Override
        public void put(String key, Object value) {
            throw new IllegalStateException("unavailable");
        }

        @Override
        public Object get(String key) {
            throw new IllegalStateException("unavailable");
        }

        @Override
        public long increment(String key) {
            throw new IllegalStateException("unavailable");
        }

        @Override
        public boolean remove(String key) {
            throw new IllegalStateException("unavailable");
        }

        @Override
        public void clear() {
            throw new IllegalStateException("unavailable");
        }
    }
}
