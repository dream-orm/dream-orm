package com.dream.system.core.executor;

import com.dream.system.cache.CacheKey;
import com.dream.system.config.MappedStatement;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * Session 级缓存执行器。
 * 使用会话私有 Map 缓存本次 Session 内的查询，并在关闭或数据变更时清理。
 */
public class SessionCacheExecutor extends AbstractCacheExecutor {
    private final Map<CacheKey, Object> cacheMap =
            new ConcurrentHashMap<>(4);

    public SessionCacheExecutor(Executor executor) {
        super(executor);
    }

    @Override
    protected Object queryFromCache(MappedStatement mappedStatement) {
        return cacheMap.get(mappedStatement.getUniqueKey());
    }

    @Override
    protected void storeObject(MappedStatement mappedStatement, Object value) {
        cacheMap.put(mappedStatement.getUniqueKey(), value);
    }

    @Override
    protected void clearObject(MappedStatement mappedStatement) {
        cacheMap.clear();
    }

    @Override
    public void close() {
        super.close();
        cacheMap.clear();
    }

    @Override
    protected boolean cache(MappedStatement mappedStatement) {
        return mappedStatement.getUniqueKey() != null;
    }
}
