---
description: "Cache 接口、MemoryCache、VersionCache/CacheStore、二级缓存与 session 缓存的默认开关及启用方式。"
---

# 缓存

dream-orm 有两层缓存，默认行为不同，先分清：

| 层次 | 默认 | 控制方式 |
| --- | --- | --- |
| Session 级缓存 | **开启** | `CacheFactory.isSessionCache()` 默认返回 `true`，`DefaultCacheFactory.sessionCache = true` |
| 二级缓存（跨会话） | **关闭** | 未配置 `Cache` 时 `DefaultCacheFactory.getCache()` 返回 `null`，`DefaultSessionFactory.openSession()` 不会加入 `CacheExecutor` |

`dream.cache` 配置的是**二级缓存**；Session 级缓存默认开启，二级缓存默认关闭。

## Cache 接口

```java
public interface Cache {
    default boolean cache(MappedStatement mappedStatement) { return true; }
    void put(MappedStatement mappedStatement, Object value);
    Object get(MappedStatement mappedStatement);
    void remove(MappedStatement mappedStatement);
    void clear();
}
```

覆写 `cache(MappedStatement)` 返回 `false` 可让指定语句不参与缓存。

## MemoryCache：按表隔离

`com.dream.system.cache.MemoryCache` 用两级索引实现「写操作只清相关表」：

```text
tableMap : 表名        → Set<CacheKey>（该表关联的方法 key）
indexMap : 方法 key    → (参数 key → 缓存值)
```

`put()` 时把 `MappedStatement.getTableSet()` 里的每张表都登记到 `tableMap`；`remove()` 时按本次语句涉及的表，只清理这些表对应的方法 key，而不是 `clear()` 全量。

构造器：

```java
public MemoryCache()                       // 委托 this(100, 0.25)
public MemoryCache(int limit, double rate) // limit <= 0 或 rate 不在 (0,1] 时抛异常
```

`limit` 是单个方法 key 下的缓存条目上限，超过时淘汰最久未使用的条目。`rate` 是兼容既有配置而保留的参数，当前仅参与合法性校验，LRU 淘汰不依赖该值。

## VersionCache 与 CacheStore

`com.dream.drive.cache.VersionCache` 是基于表版本号的二级缓存实现，适合 Redis 等跨实例存储。

- 缓存 key 由语句 `uniqueKey` 与涉及表的当前版本号共同组成，表名会先排序，避免集合遍历顺序影响 key。
- 查询命中时直接读取组合 key；`remove()` 不删除历史缓存，而是将语句涉及表的版本号原子加一，旧版本 key 不再命中。
- 写入完成后立即递增版本号，旧缓存由 TTL 自然回收。TTL 建议控制为 5～10 分钟，避免高频写入产生过多历史数据。
- `CacheStore` 异常时，`put()`、`get()`、`remove()`、`clear()` 会降级为不使用缓存，不阻断数据库操作。
- 默认 `VersionCache(CacheStore)` 会缓存所有带 `uniqueKey` 和 `tableSet` 的查询；如果租户、权限等运行时条件不会反映到 `uniqueKey`，应使用 `VersionCache(CacheStore, Predicate<MappedStatement>)` 只放行安全的查询。

`com.dream.drive.cache.CacheStore` 是版本缓存的底层存储接口：

```java
public interface CacheStore {
    void put(String key, Object value);
    Object get(String key);
    default long getLong(String key);
    long increment(String key);
    boolean remove(String key);
    void clear();
}
```

对接 Redis 等存储时，`increment()` 必须使用存储端原子自增，版本号不要设置过期时间；`clear()` 只清理缓存命名空间，避免影响业务 key。

## 三种启用方式

```java
// ① 只注册缓存实现
@Bean
public Cache cache() {
    return new MemoryCache(100, 0.25);
}

// ② 自定义缓存工厂（可同时关闭 session 级缓存）
@Bean
public CacheFactory cacheFactory() {
    DefaultCacheFactory factory = new DefaultCacheFactory();
    factory.setSessionCache(true);
    factory.setCache(new MemoryCache());
    return factory;
}
```

```yaml
# ③ 配置文件指定实现类全名（要求有无参构造）
dream:
  cache: com.dream.system.cache.MemoryCache
```

接 Redis 等外部缓存时，可实现 `CacheStore` 并通过 `VersionCache` 注册为 `Cache` Bean，也可以直接实现 `Cache` 接口并注册。

## 使用建议

- 适合「单系统、写操作全部经过 dream-orm」的场景：框架能看到所有写操作，才能正确失效缓存。
- 有其它系统或人工直接改库时请谨慎开启二级缓存，缓存无法感知外部写入。
- 开启动态表名后，表集合会变化，缓存命中与失效要额外评估，见[动态表名](/plugin/dynamic)。
- 压测对比时记得统一缓存开关，否则重复查询结果不可比。

## 相关

- [架构与执行链路](/guide/architecture)
- [配置项总表](/reference/config)
