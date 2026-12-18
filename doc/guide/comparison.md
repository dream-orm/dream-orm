---
description: "dream-orm 与 MyBatis-Flex、MyBatis-Plus 在跨平台、治理能力、分页与链式写法上的差异。"
---

# 功能对比

对比基于 1.5.0 的实现方式，重点看「能力落在哪一层」——这决定了手写 SQL 能否一并受益。

| 维度 | dream-orm | MyBatis-Flex | MyBatis-Plus |
| --- | --- | --- | --- |
| SQL 跨平台 | 抽象树级翻译，`@Sql` 手写 SQL 同样生效 | 主要作用于生成的 SQL | 主要作用于生成的 SQL |
| 第三方依赖 | 核心模块零依赖 | 依赖 MyBatis | 依赖 MyBatis |
| 单表 CRUD | `TemplateMapper`，视图类可只取需要的列 | 继承父类接口 | 继承父类接口 |
| 跨表/复杂查询 | `@Sql` + `@*` 推导列、`@Fetch` 子查询、链式 join/union | 支持 | 手写 SQL 为主 |
| 分页 | `PageInject` + `PageHandler` 改写抽象树，手写 SQL 加 `@PageQuery` 即可 | 方言分页 | 方言分页 |
| 链式写法 | 编译期 APT 生成字段定义，顺序与 SQL 一致 | 编译期 APT | Lambda 表达式 |
| 多主键 / 复合主键 | 支持（多个 `@Id`） | 支持 | 不支持 |
| 数据校验 | 字段注解 + `Validator`，可联动数据库（`@NotExist`） | 需自行实现 | 需自行实现 |
| 数据填充 | `@Wrap` + `Wrapper`，按 INSERT / UPDATE 区分 | 支持 | 支持 |
| 自定义类型转换器 | `TypeHandlerFactory` 按类型选择，可替换 | 支持 | 支持 |
| 多租户 | `TenantInject` 改写抽象树，手写 SQL 生效 | 生成 SQL 生效 | 依赖拦截器 / SQL 解析 |
| 逻辑删除 | `LogicInject` 把 delete 改写为 update，手写 SQL 生效 | 生成 SQL 生效 | 生成 SQL 生效 |
| 乐观锁 | `VersionInject` | 支持 | 支持 |
| 数据权限 | `PermissionInject` | 需自行实现 | 需自行实现 |
| 动态表名 | `DynamicInject` | 支持 | 支持 |
| 关键字转义 | `TransformInject` + 关键字清单 | 视配置 | 视配置 |
| 字段拦截 | `@Processor` + `ActionProcessor`，内置 `@Fetch` | 需自行实现 | 需自行实现 |
| SQL 审计 | `Listener` + `AbstractAuditListener`，支持字段级变更对比 | 拦截器 | 拦截器 |
| 缓存 | `MemoryCache` 按表隔离，写操作只清相关表 | 简单缓存 | 简单缓存 |
| 多数据源 / 分片 | `@EnableShare` + `@Share` + `ShardStrategy` | 支持 | 支持 |
| 时序数据库 | `dream-orm-tdengine` 单独模块 | 无 | 无 |

## 差异的根源

- **一种 SQL，多库运行**：不靠「为每种数据库生成一套 SQL」，而是把 SQL 解析成抽象树后由 `ToSQL` 渲染，所以手写 SQL 也能跨库。
- **插件挂在编译阶段**：`Inject` 改的是抽象树，不是最终字符串，因此分页、多租户、逻辑删除对 `@Sql` 与模板 SQL 一视同仁。
- **内置能力收在框架里**：校验、填充、审计、字段拦截都有对应扩展点，不必再拼一套拦截器链。

::: info
本表描述实现机制，不构成性能或成熟度评价。压测方法见[性能与压测](/guide/benchmark)。
:::
