package com.dream.system.cache;

import com.dream.system.config.MappedStatement;
import com.dream.util.common.ObjectUtil;
import com.dream.util.exception.DreamRunTimeException;

import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 内存缓存实现。
 * 维护索引与值两级缓存，并根据写操作关联清理受影响的查询结果。
 */
public class MemoryCache implements Cache {
    private final int limit;
    protected Map<String, Set<CacheKey>> tableMap = new ConcurrentHashMap<>(512);
    protected Map<CacheKey, Map<CacheKey, Object>> indexMap = new ConcurrentHashMap<>();

    public MemoryCache() {
        this(100, 0.25);
    }

    public MemoryCache(int limit, double rate) {
        if (limit <= 0) {
            throw new DreamRunTimeException("参数limit必须大于0");
        }
        if (rate <= 0 || rate > 1) {
            throw new DreamRunTimeException("参数rate介于0-1之间");
        }
        this.limit = limit;
        // rate 参数保留用于兼容旧配置，淘汰策略已改为 LRU
    }

    @Override
    public void put(MappedStatement mappedStatement, Object value) {
        CacheKey uniqueKey = mappedStatement.getUniqueKey();
        Set<String> tableSet = mappedStatement.getTableSet();
        if (uniqueKey != null && !ObjectUtil.isNull(tableSet)) {
            CacheKey methodKey = mappedStatement.getMethodKey();
            for (String table : tableSet) {
                Set<CacheKey> cacheKeySet = tableMap.computeIfAbsent(table, key -> Collections.newSetFromMap(new ConcurrentHashMap<>(16)));
                cacheKeySet.add(methodKey);
            }
            Map<CacheKey, Object> keyMap = indexMap.computeIfAbsent(methodKey, key -> newKeyMap());
            keyMap.put(uniqueKey, value);
        }
    }

    /**
     * 每个方法一个 LRU 缓存，超过 limit 时淘汰最久未使用的条目
     */
    private Map<CacheKey, Object> newKeyMap() {
        return Collections.synchronizedMap(new LinkedHashMap<CacheKey, Object>(16, 0.75f, true) {
            @Override
            protected boolean removeEldestEntry(Map.Entry<CacheKey, Object> eldest) {
                return size() > limit;
            }
        });
    }

    @Override
    public Object get(MappedStatement mappedStatement) {
        CacheKey uniqueKey = mappedStatement.getUniqueKey();
        if (uniqueKey != null) {
            CacheKey methodKey = mappedStatement.getMethodKey();
            Map<CacheKey, Object> keyMap = indexMap.get(methodKey);
            if (keyMap != null) {
                return keyMap.get(uniqueKey);
            }
        }
        return null;
    }

    @Override
    public void remove(MappedStatement mappedStatement) {
        Set<String> tableSet = mappedStatement.getTableSet();
        if (!ObjectUtil.isNull(tableSet)) {
            for (String table : tableSet) {
                Set<CacheKey> cacheKeySet = tableMap.get(table);
                if (!ObjectUtil.isNull(cacheKeySet)) {
                    for (CacheKey cacheKey : cacheKeySet) {
                        Map<CacheKey, Object> keyMap = indexMap.remove(cacheKey);
                        if (!ObjectUtil.isNull(keyMap)) {
                            keyMap.clear();
                        }
                    }
                    cacheKeySet.clear();
                    tableMap.remove(table, cacheKeySet);
                }
            }
        }
    }

    @Override
    public void clear() {
        for (Set<CacheKey> cacheKeySet : tableMap.values()) {
            cacheKeySet.clear();
        }
        tableMap.clear();
        for (Map<CacheKey, Object> cacheKeyMap : indexMap.values()) {
            cacheKeyMap.clear();
        }
        indexMap.clear();
    }
}
