package com.dream.system.core.executor;


import com.dream.system.cache.CacheKey;
import com.dream.system.config.BatchMappedStatement;
import com.dream.system.config.Command;
import com.dream.system.config.MappedStatement;
import com.dream.system.core.session.Session;

import java.sql.SQLException;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 缓存执行器模板。
 * 在委托真实执行器之前查询缓存，之后按读写出入更新或清理缓存。
 */
public abstract class AbstractCacheExecutor implements Executor {
    protected Executor nextExecutor;
    protected Set<CacheKey> nullSet = ConcurrentHashMap.newKeySet();

    public AbstractCacheExecutor(Executor nextExecutor) {
        this.nextExecutor = nextExecutor;
    }

    @Override
    public Object execute(MappedStatement mappedStatement, Session session) throws SQLException {
        Command command = mappedStatement.getCommand();
        if (Command.QUERY == command) {
            return query(mappedStatement, session);
        } else {
            return update(mappedStatement, session);
        }
    }

    protected Object query(MappedStatement mappedStatement, Session session) throws SQLException {
        Object result;
        if (cache(mappedStatement)) {
            CacheKey uniqueKey = mappedStatement.getUniqueKey();
            result = queryFromCache(mappedStatement);
            if (result == null
                    && (uniqueKey == null
                    || !nullSet.contains(uniqueKey))) {
                result = nextExecutor.execute(mappedStatement, session);
                if (result != null) {
                    storeObject(mappedStatement, result);
                    if (uniqueKey != null) {
                        nullSet.remove(uniqueKey);
                    }
                } else if (uniqueKey != null) {
                    nullSet.add(uniqueKey);
                }
            }
        } else {
            result = nextExecutor.execute(mappedStatement, session);
        }
        return result;
    }

    protected Object update(MappedStatement mappedStatement, Session session) throws SQLException {
        Object result = nextExecutor.execute(mappedStatement, session);
        clearObject(mappedStatement);
        nullSet.clear();
        return result;
    }

    protected Object batch(BatchMappedStatement batchMappedStatement, Session session) throws SQLException {
        Object result = nextExecutor.execute(batchMappedStatement, session);
        clearObject(batchMappedStatement);
        nullSet.clear();
        return result;
    }

    @Override
    public boolean isAutoCommit() {
        return nextExecutor.isAutoCommit();
    }

    @Override
    public void commit() {
        nextExecutor.commit();
    }

    @Override
    public void rollback() {
        nextExecutor.rollback();
    }

    @Override
    public void close() {
        nextExecutor.close();
        nullSet.clear();
    }

    protected abstract boolean cache(MappedStatement mappedStatement);

    protected abstract Object queryFromCache(MappedStatement mappedStatement);

    protected abstract void storeObject(MappedStatement mappedStatement, Object value);

    protected abstract void clearObject(MappedStatement mappedStatement);
}
