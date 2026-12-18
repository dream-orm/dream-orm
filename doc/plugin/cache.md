---
description: "Cache 接口、MemoryCache 两级索引结构、二级缓存与 session 缓存的默认开关及三种启用方式。"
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

`limit` 是单个方法 key 下的缓存条目上限，超过时按 `rate` 比例随机清理。

::: info
源码里**没有** `ExtendCache` 类；「索引缓存 + 值缓存」的两级结构就在 `MemoryCache` 内部。1.4.3 另外新增了 `com.dream.drive.cache.VersionCache`（版本缓存）与 `CacheStore`。
:::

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

接 Redis 等外部缓存时，实现 `Cache` 接口并注册为 Bean 即可。

## 使用建议

- 适合「单系统、写操作全部经过 dream-orm」的场景：框架能看到所有写操作，才能正确失效缓存。
- 有其它系统或人工直接改库时请谨慎开启二级缓存，缓存无法感知外部写入。
- 开启动态表名后，表集合会变化，缓存命中与失效要额外评估，见[动态表名](/plugin/dynamic)。
- 压测对比时记得统一缓存开关，否则重复查询结果不可比。

## 相关

- [架构与执行链路](/guide/architecture)
- [配置项总表](/reference/config)
- [性能对比](/guide/benchmark)
