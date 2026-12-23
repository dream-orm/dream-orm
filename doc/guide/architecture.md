---
description: "dream-orm 的装配结构、SQL 执行链路与执行器链，说明插件为什么对手写 SQL 也生效。"
---

# 架构与执行链路

理解这一页，基本就能解释框架里大部分「为什么」。

## 装配层

`dream-orm-spring-boot-starter` 注册了两个自动装配类：

- `com.dream.boot.autoconfigure.DreamAutoConfiguration`：21 个 `@Bean`
- `com.dream.boot.autoconfigure.DreamConfigurationBean`：`ConfigurationBean`（负责包扫描与 Mapper 注册）

两者都标注 `@ConditionalOnSingleCandidate(DataSource.class)` 与 `@AutoConfigureAfter(DataSourceAutoConfiguration.class)`，且**每个 Bean 都带 `@ConditionalOnMissingBean`**，因此任何组件都可以用同名类型的自定义 Bean 覆盖。

自动装配的主要组件：

| 层次 | 组件 |
| --- | --- |
| SQL 编译 | `CompileFactory`、`MyFunctionFactory`、`InvokerFactory`、`PluginFactory`、`InjectFactory` |
| 翻译 | `ToSQL`、`DialectFactory` |
| 执行 | `StatementHandler`、`ResultSetHandler`、`SessionFactory`、`SessionHolder`、`SessionTemplate` |
| 治理 | `CacheFactory`、`TypeHandlerFactory`、`ListenerFactory`、`DataSourceFactory`、`TransactionFactory`、`SessionFactoryBuilder` |
| 业务入口 | `TemplateMapper`、`FlexMapper`、`Sequence` |

::: warning
`JdbcMapper` **不在**自动装配列表里，见[不翻译的原始 SQL](/usage/jdbc)。
:::

## 一条 SQL 的执行链路

以 `accountMapper.selectById(1)` 为例：

```text
Mapper 方法 / TemplateMapper / FlexMapper / JdbcMapper
   │
   │ ① 解析 @Sql、@Provider 或模板注解，得到 MethodInfo
   ▼
CompileFactory 编译 SQL（展开 @arg、@foreach、@* 等 @函数）
   │
   │ ② InjectFactory 依次执行 Inject（多租户、数据权限、逻辑删除、分页…）
   ▼
SQL 抽象树 Statement
   │
   │ ③ DialectFactory.compile → ToSQL.toStr 渲染为目标库 SQL
   ▼
MappedStatement（最终 SQL + 参数 + 表集合 + 缓存 key）
   │
   │ ④ Listener.before → 执行器链
   ▼
StatementHandler 执行 → ResultSetHandler 映射结果
   │
   │ ⑤ Listener.afterReturn / exception，非事务时自动提交
   ▼
返回 Bean / Map / 基础类型
```

关键源码位置：

| 步骤 | 位置 |
| --- | --- |
| 编译 → 注入 → 翻译的顺序 | `AbstractDialectFactory.compile(MethodInfo, Map)` |
| 分页改写 | `PageHandler`（`ToSQL.toStr` 遍历 handler 时触发），COUNT 查询由 `PageAction` 在 InitAction 阶段执行 |
| 监听与执行 | `ListenerExecutor`、`JdbcExecutor` |
| 结果映射 | `DefaultResultSetHandler`，仅对 `Command.QUERY` 生效 |

完整的执行器链（由外到内）：

```text
ActionExecutor → ListenerExecutor → CacheExecutor → SessionCacheExecutor → JdbcExecutor
```

其中 `CacheExecutor` 仅在配置了二级缓存时加入，`SessionCacheExecutor` 在 `CacheFactory.isSessionCache()` 为 `true` 时加入（默认就是 `true`）。

## 两个直接结论

**1. 手写 SQL 也会被插件改写。**

`@Sql` 里写的同样是 MySQL 语法，同样先编译成抽象树；`Inject` 作用于树，而不是作用于「模板生成的 SQL」。因此多租户、逻辑删除、数据权限对 `@Sql` 一样生效。反过来说，如果你在 SQL 里已经手写了 `tenant_id = ?`，插件会再追加一次条件（结果正确但冗余）。

**2. 排查问题只需看一个地方。**

翻译发生在注入之后，`DebugListener` 打印的 `mappedStatement.getSql()` 就是最终下发的 SQL。看到它，就能立刻判断问题出在「插件注入」还是「方言翻译」。

## 关于缓存

`MappedStatement` 会携带 `tableSet`（本次语句涉及的表）与缓存 key。`MemoryCache` 用 `tableMap`（表名 → 方法 key 集合）和 `indexMap`（方法 key → 参数 key → 值）两级结构，写操作只清理 `tableSet` 涉及的表，不做全量失效。详见 [缓存](/plugin/cache)。

## 相关

- [集成方式](/guide/integration)
- [方言与 SQL 翻译](/core/dialect)
- [插件启用方式](/plugin/)
