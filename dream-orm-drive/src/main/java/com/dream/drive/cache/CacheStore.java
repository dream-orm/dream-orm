package com.dream.drive.cache;

/**
 * 二级缓存的底层存储抽象，供 {@link VersionCache} 使用。
 *
 * <p>实现类通常对接 Redis 等跨实例共享的存储，需要满足：</p>
 * <ul>
 *     <li>缓存 key 使用独立命名空间，避免与业务 key 冲突；</li>
 *     <li>{@link #clear()} 只清理该命名空间，不影响业务数据；</li>
 *     <li>{@link #increment(String)} 必须原子。版本号不要设置过期时间，
 *     否则版本回退后可能重新命中旧缓存。</li>
 * </ul>
 */
public interface CacheStore {

    /**
     * 写入缓存数据。
     *
     * @param key   缓存 key
     * @param value 缓存值
     */
    void put(String key, Object value);

    /**
     * 读取缓存数据。
     *
     * @param key 缓存 key
     * @return 缓存值，不存在时返回 null
     */
    Object get(String key);

    /**
     * 读取数值，不存在时返回 0。
     *
     * <p>版本号请用本方法读取：Redis 等存储的自增值和普通对象编码不同，
     * 直接 {@link #get(String)} 可能读不出来。</p>
     *
     * @param key 缓存 key
     * @return 数值，不存在时返回 0
     */
    default long getLong(String key) {
        Object value = get(key);
        if (value == null) {
            return 0L;
        }
        return value instanceof Number ? ((Number) value).longValue() : Long.parseLong(value.toString());
    }

    /**
     * 原子自增并返回自增后的值。
     *
     * @param key 缓存 key
     * @return 自增后的值
     */
    long increment(String key);

    /**
     * 删除指定缓存，供手动清理单个 key 使用（{@link VersionCache} 自身不调用）。
     *
     * @param key 缓存 key
     * @return 是否删除成功
     */
    boolean remove(String key);

    /**
     * 清空当前命名空间下的所有缓存数据和版本号。
     */
    void clear();
}
