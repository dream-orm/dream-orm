package com.dream.system.cache;


/**
 * 默认缓存工厂。
 * 向 SessionFactory 提供可选的共享 {@link Cache} 实例，并控制是否启用会话级缓存。
 */
public class DefaultCacheFactory implements CacheFactory {
    private Cache cache;
    private boolean sessionCache = true;

    @Override
    public Cache getCache() {
        return cache;
    }

    public void setCache(Cache cache) {
        this.cache = cache;
    }

    @Override
    public boolean isSessionCache() {
        return sessionCache;
    }

    public void setSessionCache(boolean sessionCache) {
        this.sessionCache = sessionCache;
    }
}
