package com.dream.system.core.executor;

import com.dream.system.cache.Cache;
import com.dream.system.config.MappedStatement;

/**
 * 全局缓存执行器。
 * 将缓存读写委托给 {@link Cache}，用于跨会话共享查询结果。
 */
public class CacheExecutor extends AbstractCacheExecutor {
    protected Cache cache;

    public CacheExecutor(Executor executor, Cache cache) {
        super(executor);
        this.cache = cache;
    }

    @Override
    protected boolean cache(MappedStatement mappedStatement) {
        return cache.cache(mappedStatement);
    }

    @Override
    protected Object queryFromCache(MappedStatement mappedStatement) {
        return cache.get(mappedStatement);
    }

    @Override
    protected void storeObject(MappedStatement mappedStatement, Object value) {
        cache.put(mappedStatement, value);
    }

    @Override
    protected void clearObject(MappedStatement mappedStatement) {
        cache.remove(mappedStatement);
    }
}

