package com.dream.tests.system.cache;

import com.dream.system.cache.CacheKey;
import com.dream.system.cache.MemoryCache;
import com.dream.system.config.Command;
import com.dream.system.config.MappedStatement;
import com.dream.system.config.MethodInfo;
import com.dream.system.core.executor.CacheExecutor;
import com.dream.system.core.executor.Executor;
import com.dream.system.core.session.Session;
import org.junit.jupiter.api.Test;

import java.util.Collections;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 全局缓存执行器的空值缓存失效测试。
 */
class CacheExecutorTest {

    @Test
    void clearsCachedNullResultsAfterWriteOperations() throws Exception {
        AtomicInteger queryCalls = new AtomicInteger();
        AtomicReference<Object> queryResult = new AtomicReference<>();
        Executor delegate = new Executor() {
            @Override
            public Object execute(
                    MappedStatement mappedStatement,
                    Session session
            ) {
                if (mappedStatement.getCommand() == Command.QUERY) {
                    queryCalls.incrementAndGet();
                    return queryResult.get();
                }
                return 1;
            }

            @Override
            public void commit() {
            }

            @Override
            public void rollback() {
            }

            @Override
            public void close() {
            }

            @Override
            public boolean isAutoCommit() {
                return true;
            }
        };
        CacheExecutor executor =
                new CacheExecutor(delegate, new MemoryCache());
        MappedStatement query = statement("query", Command.QUERY);
        MappedStatement update = statement("update", Command.UPDATE);

        assertNull(executor.execute(query, null));
        assertNull(executor.execute(query, null));
        assertEquals(1, queryCalls.get());

        queryResult.set("fresh");
        executor.execute(update, null);

        assertSame("fresh", executor.execute(query, null));
        assertEquals(2, queryCalls.get());
    }

    @Test
    void statementsWithoutCacheKeyBypassNullMarkers() throws Exception {
        AtomicInteger queryCalls = new AtomicInteger();
        Executor delegate = new Executor() {
            @Override
            public Object execute(
                    MappedStatement mappedStatement,
                    Session session
            ) {
                queryCalls.incrementAndGet();
                return null;
            }

            @Override
            public void commit() {
            }

            @Override
            public void rollback() {
            }

            @Override
            public void close() {
            }

            @Override
            public boolean isAutoCommit() {
                return true;
            }
        };
        CacheExecutor executor =
                new CacheExecutor(delegate, new MemoryCache());
        MappedStatement query = new MappedStatement.Builder()
                .methodInfo(new MethodInfo())
                .command(Command.QUERY)
                .sql("select 1")
                .tableSet(Collections.singleton("account"))
                .build();

        assertNull(executor.execute(query, null));
        assertNull(executor.execute(query, null));
        assertEquals(2, queryCalls.get());
    }

    private MappedStatement statement(
            String methodName,
            Command command
    ) {
        CacheKey methodKey = new CacheKey();
        methodKey.update(methodName);
        return new MappedStatement.Builder()
                .methodInfo(new MethodInfo().setMethodKey(methodKey))
                .command(command)
                .sql("select 1")
                .tableSet(Collections.singleton("account"))
                .build();
    }
}
