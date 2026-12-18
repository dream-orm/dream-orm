package com.dream.drive.cache;

import com.dream.system.cache.Cache;
import com.dream.system.cache.CacheKey;
import com.dream.system.config.MappedStatement;
import com.dream.util.common.ObjectUtil;
import com.dream.util.exception.DreamRunTimeException;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

/**
 * 基于版本号的二级缓存，适配 Redis 等分布式存储。
 *
 * <p>把每张表想象成有一个“第几代”的计数器：</p>
 * <pre>
 * 查询：key = 参数 + 各表当前代数      -- 命中就直接返回
 * 写表：该表代数 + 1                  -- 旧 key 的代数对不上，永远不再命中
 * </pre>
 *
 * <p>所以写操作不需要知道有哪些缓存，也不删除任何缓存，只做一次自增（O(1)）；
 * 旧缓存没人再读，到期后由存储自动回收。代价是读的时候每张表要多查一次代数。</p>
 *
 * <p>旧缓存不会被立即删除，TTL 不宜过长（建议 5~10 分钟），
 * 否则写频繁时 Redis 会堆积好几代旧数据。</p>
 *
 * <p>默认缓存所有查询。如果 SQL 会在运行时追加租户、权限等条件（这些条件不进入 uniqueKey），
 * 不同租户可能命中同一条缓存，此时请使用 {@link #VersionCache(CacheStore, Predicate)}
 * 只放行安全的查询。</p>
 *
 * <p>注意：写语句执行后立即自增，此时事务可能尚未提交，该窗口内的并发读会把旧数据写进新代数，
 * 因此 TTL 也不宜过长。</p>
 */
public class VersionCache implements Cache {

    private static final String VERSION_PREFIX = "~ver:";

    private final CacheStore store;
    private final Predicate<MappedStatement> cacheFilter;

    /**
     * 缓存所有可缓存的查询。
     *
     * @param store 底层存储
     */
    public VersionCache(CacheStore store) {
        this(store, mappedStatement -> true);
    }

    /**
     * @param store       底层存储
     * @param cacheFilter 过滤器：返回 true 的查询才读写缓存
     */
    public VersionCache(CacheStore store, Predicate<MappedStatement> cacheFilter) {
        if (store == null) {
            throw new DreamRunTimeException("CacheStore不能为空");
        }
        if (cacheFilter == null) {
            throw new DreamRunTimeException("cacheFilter不能为空");
        }
        this.store = store;
        this.cacheFilter = cacheFilter;
    }

    @Override
    public boolean cache(MappedStatement mappedStatement) {
        return mappedStatement.getUniqueKey() != null
                && !ObjectUtil.isNull(mappedStatement.getTableSet())
                && cacheFilter.test(mappedStatement);
    }

    @Override
    public void put(MappedStatement mappedStatement, Object value) {
        try {
            String key = buildKey(mappedStatement);
            if (key != null) {
                store.put(key, value);
            }
        } catch (Exception e) {
            // 缓存不可用时降级为直接查库
        }
    }

    @Override
    public Object get(MappedStatement mappedStatement) {
        try {
            String key = buildKey(mappedStatement);
            return key == null ? null : store.get(key);
        } catch (Exception e) {
            return null;
        }
    }

    /**
     * 写表后让该表的旧缓存失效：只把版本号加一，不删除任何缓存数据。
     */
    @Override
    public void remove(MappedStatement mappedStatement) {
        try {
            Set<String> tableSet = mappedStatement.getTableSet();
            if (ObjectUtil.isNull(tableSet)) {
                return;
            }
            for (String table : tableSet) {
                store.increment(VERSION_PREFIX + table);
            }
        } catch (Exception e) {
            // 自增失败只会让旧缓存多活一个 TTL，不影响本次写入
        }
    }

    @Override
    public void clear() {
        try {
            store.clear();
        } catch (Exception e) {
            // 清理失败时等缓存自然过期
        }
    }

    /**
     * 缓存 key = uniqueKey + 按表名排序后的各表版本号。
     * 排序是为了让同一组表无论遍历顺序如何，生成的 key 都一致。
     *
     * @return 缓存 key，语句不可缓存时返回 null
     */
    private String buildKey(MappedStatement mappedStatement) {
        CacheKey uniqueKey = mappedStatement.getUniqueKey();
        Set<String> tableSet = mappedStatement.getTableSet();
        if (uniqueKey == null || ObjectUtil.isNull(tableSet)) {
            return null;
        }
        List<String> tables = new ArrayList<>(tableSet);
        Collections.sort(tables);
        StringBuilder key = new StringBuilder(uniqueKey.toKeyString());
        for (String table : tables) {
            key.append(':').append(store.getLong(VERSION_PREFIX + table));
        }
        return key.toString();
    }
}
