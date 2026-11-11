---
description: "dream.* 全部 9 个配置项的类型、默认值、读取方式与完整 YAML 示例。"
---

# 配置项总表

配置绑定类是 `com.dream.boot.autoconfigure.DreamProperties`（空壳，标注 `@ConfigurationProperties(prefix = "dream")`），字段全部继承自 `com.dream.drive.config.DreamProperties`，Spring Boot 与 Solon 共用。

## 全部配置项

| 配置项 | 类型 | 字段默认值 | 说明 |
| --- | --- | --- | --- |
| `dream.toSQL` | `String` | `null` | 方言类全名；不配时运行时兜底 `new ToMySQL()` |
| `dream.cache` | `String` | `null` | 二级缓存实现类全名；不配则不开启二级缓存 |
| `dream.myFunctionFactory` | `String` | `null` | 自定义函数工厂类全名；不配用 `DefaultMyFunctionFactory` |
| `dream.interceptors` | `String[]` | `null` | 拦截器（`Interceptor`）类全名 |
| `dream.injects` | `String[]` | `null` | 注入插件（`Inject`）类全名，如多租户、逻辑删除 |
| `dream.listeners` | `String[]` | `null` | 监听器（`Listener`）类全名，如 `DebugListener` |
| `dream.tablePackages` | `List<String>` | `null` | 表类扫描包 |
| `dream.mapperPackages` | `List<String>` | `null` | Mapper 接口扫描包 |
| `dream.datasource` | `Map<String, Map<String, Object>>` | `null` | 多数据源配置，仅配合 `@EnableShare` 生效 |

::: warning 三个容易忽略的细节
1. **所有字段默认值都是 `null`**，「默认方言 ToMySQL」「默认自增主键」等行为来自自动装配的 if/else 分支，不是字段默认值。
2. `tablePackages` / `mapperPackages` **没有 getter/setter**，由 `com.dream.boot.bean.ConfigurationBean` 通过 `Environment.getProperty("dream.tablePackages[0]")` 之类的索引读取；Solon 侧用 `context.cfg().getList(...)`。YAML 写列表即可。
3. `interceptors` 对应的 Java 字段名是 `Interceptors`（首字母大写），配置 key 由 setter `setInterceptors` 决定为 `dream.interceptors`。
:::

仓库中**没有** `additional-spring-configuration-metadata.json`，因此 IDE 不会给出这些配置项的提示与描述。

## `interceptors` 与 `injects` 的区别

| 配置 | 类型 | 用途 |
| --- | --- | --- |
| `dream.interceptors` | `Interceptor` | 由 `PluginFactory` 装配的代理拦截器 |
| `dream.injects` | `Inject` | 编译阶段改写抽象树的治理插件（多租户、逻辑删除等），见[插件启用方式](/plugin/) |

两者都可以改用「注册同类型 Bean」的方式配置，且 Bean 方式能注入业务依赖，更推荐。

## 完整示例

```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/demo
    username: root
    password: 123456

dream:
  # 目标方言，不配默认 ToMySQL
  toSQL: com.dream.antlr.sql.ToPostgreSQL

  # 实体与 Mapper 扫描包
  tablePackages:
    - com.example.demo
  mapperPackages:
    - com.example.demo

  # 输出最终 SQL（开发环境建议打开）
  listeners:
    - com.dream.drive.listener.DebugListener

  # 二级缓存（不配则不开启）
  # cache: com.dream.system.cache.MemoryCache

  # 治理插件（要求无参构造；复杂场景建议注册 Inject[] Bean）
  # injects:
  #   - com.example.MyTenantInject
```

多数据源场景（配合 `@EnableShare`）：

```yaml
dream:
  datasource:
    master:
      driverClassName: com.mysql.cj.jdbc.Driver
      jdbcUrl: jdbc:mysql://127.0.0.1:3306/demo
      username: root
      password: 123456
    slave:
      driverClassName: com.mysql.cj.jdbc.Driver
      jdbcUrl: jdbc:mysql://127.0.0.1:3307/demo
      username: root
      password: 123456
```

见 [多数据源与分片](/plugin/datasource)。

## 配置优先级（方言）

```text
自定义 DialectFactory Bean > 自定义 ToSQL Bean > dream.toSQL > 默认 ToMySQL
```

因为自动装配的 `dialectFactory(ToSQL)` 也带 `@ConditionalOnMissingBean`，注册了自己的 `DialectFactory` 后，`ToSQL` Bean 与 `dream.toSQL` 都会被绕过。详见 [支持的数据库](/guide/database)。

## 相关

- [集成方式](/guide/integration)
- [插件启用方式](/plugin/)
- [缓存](/plugin/cache)
