package com.dream.tests.system.cache;

import com.dream.system.cache.CacheKey;
import com.dream.system.cache.DefaultCacheFactory;
import com.dream.system.cache.MemoryCache;
import com.dream.system.config.MappedParam;
import com.dream.system.config.MappedStatement;
import com.dream.system.config.MethodInfo;
import com.dream.util.exception.DreamRunTimeException;
import org.junit.jupiter.api.Test;

import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

class MemoryCacheTest {

    @Test
    void putsAndGetsByMethodAndParameterValues() {
        MemoryCache cache = new MemoryCache();
        MappedStatement putStatement = statement(table("account"), 10);

        cache.put(putStatement, "value");

        assertSame("value", cache.get(statement(table("account"), 10)));
        assertNull(cache.get(statement(table("account"), 11)));
    }

    @Test
    void removingAnyStatementInvalidatesEveryEntryForItsTables() {
        MemoryCache cache = new MemoryCache();
        Set<String> tables = tables("account", "profile");
        cache.put(statement(tables, 10), "ten");
        cache.put(statement(tables, 11), "eleven");
        cache.put(statement("otherMethod", table("other"), 10), "other");

        cache.remove(statement(table("account"), 999));

        assertNull(cache.get(statement(tables, 10)));
        assertNull(cache.get(statement(tables, 11)));
        assertSame("other", cache.get(statement("otherMethod", table("other"), 10)));
    }

    @Test
    void clearRemovesEntriesFromEveryTable() {
        MemoryCache cache = new MemoryCache();
        cache.put(statement(table("account"), 1), "account");
        cache.put(statement(table("profile"), 1), "profile");

        cache.clear();

        assertNull(cache.get(statement(table("account"), 1)));
        assertNull(cache.get(statement(table("profile"), 1)));
    }

    @Test
    void entriesWithoutKeysOrTablesAreIgnored() {
        MemoryCache cache = new MemoryCache();
        MappedStatement noTable = new MappedStatement.Builder()
                .methodInfo(new MethodInfo().setMethodKey(new CacheKey()))
                .mappedParamList(paramList(1))
                .tableSet(Collections.emptySet())
                .build();

        cache.put(noTable, "ignored");

        assertNull(cache.get(noTable));
        cache.remove(noTable);
        cache.clear();
    }

    @Test
    void evictsTheLeastRecentlyUsedEntryPerMethod() {
        MemoryCache cache = new MemoryCache(2, 0.25);
        MappedStatement first = statement(table("account"), 1);
        MappedStatement second = statement(table("account"), 2);
        MappedStatement third = statement(table("account"), 3);
        cache.put(first, "one");
        cache.put(second, "two");

        assertSame("one", cache.get(first));
        cache.put(third, "three");

        assertSame("one", cache.get(statement(table("account"), 1)));
        assertNull(cache.get(statement(table("account"), 2)));
        assertSame("three", cache.get(statement(table("account"), 3)));
    }

    @Test
    void validatesCapacityAndCompatibilityRate() {
        DreamRunTimeException limit = assertThrows(
                DreamRunTimeException.class,
                () -> new MemoryCache(0, 0.5)
        );
        DreamRunTimeException lowRate = assertThrows(
                DreamRunTimeException.class,
                () -> new MemoryCache(10, 0)
        );
        DreamRunTimeException highRate = assertThrows(
                DreamRunTimeException.class,
                () -> new MemoryCache(10, 1.1)
        );

        assertEquals("参数limit必须大于0", limit.getMessage());
        assertEquals("参数rate介于0-1之间", lowRate.getMessage());
        assertEquals("参数rate介于0-1之间", highRate.getMessage());
    }

    @Test
    void cacheFactoryKeepsItsConfigurableValues() {
        DefaultCacheFactory factory = new DefaultCacheFactory();
        MemoryCache cache = new MemoryCache();
        assertTrue(factory.isSessionCache());
        assertNull(factory.getCache());

        factory.setCache(cache);
        factory.setSessionCache(false);

        assertSame(cache, factory.getCache());
        assertFalse(factory.isSessionCache());
    }

    private MappedStatement statement(Set<String> tables, Object... parameters) {
        return statement("queryMethod", tables, parameters);
    }

    private MappedStatement statement(String methodName, Set<String> tables, Object... parameters) {
        CacheKey methodKey = new CacheKey();
        methodKey.update(methodName);
        return new MappedStatement.Builder()
                .methodInfo(new MethodInfo().setMethodKey(methodKey))
                .mappedParamList(paramList(parameters))
                .tableSet(tables)
                .build();
    }

    private List<MappedParam> paramList(Object... values) {
        if (values.length == 0) {
            return Collections.emptyList();
        }
        MappedParam[] params = new MappedParam[values.length];
        for (int i = 0; i < values.length; i++) {
            params[i] = new MappedParam().setParamValue(values[i]);
        }
        return Arrays.asList(params);
    }

    private Set<String> table(String name) {
        return Collections.singleton(name);
    }

    private Set<String> tables(String... names) {
        return new LinkedHashSet<>(Arrays.asList(names));
    }
}
