---
description: "dream-orm 最佳实践、已删除或改名的 API 清单、常见报错定位与三步排查流程。"
---

# 最佳实践与常见问题

## 先记住这几条

**SQL 一律写 MySQL 语法。** 包括 `@Sql`、`@Fetch`、`@Provider` 返回的 SQL；不要出现 `string_agg`、`::varchar`、`rownum` 这类目标库方言写法，解析器不认识，也不会帮你转换。见 [方言与 SQL 翻译](/core/dialect)。

**业务字段放在视图/条件对象上是安全的。** 只要字段名与表字段不重名，它就会被忽略，不会进 SQL；反过来，重名即映射，这是最容易踩的坑。见 [字段映射规则](/core/mapping)。

**表类字段必须写 `@Column`。** 可以省略它的 `value`（按驼峰转下划线推导列名），但注解本身不能省。

**`@Fetch` 的 `reuse`。** 子查询里带 `@not` / `@non` / `@between` / `@foreach` 时必须设为 `false`；纯静态 SQL 保持默认 `true` 以复用编译结果。

**`@rep` 谨慎使用。** 它是字符串拼接，不走预编译；只用于表名、排序方向等结构性位置，不要拼接外部输入。

**分页交给框架。** 模板与 Flex 分页是自动的；手写 SQL 用 `@PageQuery` 或 `@limit` / `@offset`，COUNT 语句由框架改写。注意 `@limit(sql, startRow, pageSize)` 与 `@offset(sql, pageSize, startRow)` 参数顺序不同。

**插件对外部写入无知。** 开启缓存后，如果有别的系统或人工直接改库，缓存不会失效；多租户、逻辑删除、数据权限同理，它们只作用于经过框架的 SQL。

**手写 SQL 与治理插件会叠加。** 插件作用在抽象树上，所以 `@Sql` 里的表同样会被追加租户条件、逻辑删除条件；如果 SQL 里已经手写了 `tenant_id`，会出现重复条件（结果正确但不优雅）。

## 三步排查流程

```text
① 打开 DebugListener，看最终 SQL 与参数
② 确认插件的注入结果（租户 / 逻辑删除 / 分页条件）
③ 确认方言翻译结果（函数 / 分页 / 引号）
```

```yaml
dream:
  listeners:
    - com.dream.drive.listener.DebugListener
```

打印的是注入 + 翻译之后的 SQL，基本能一步定位问题在哪一层。

## 常见报错

| 现象 | 原因 | 处理 |
| --- | --- | --- |
| `TableFactory不存在表 xxx` | 实体类未被 `tablePackages` 扫描，或 `@Table` 名称与 SQL 中表名不符 | 检查扫描包配置与 `@Table` 值 |
| 「属性 xxx，没有 setter 方法」 | 结果映射时列在目标类型上找不到对应 setter（JDBC 场景按列名与驼峰匹配） | 补齐 getter/setter 或改列名 |
| `@*` 报「参数值 xx 未出现在操作表语句」 | `@*(表名)` 写的表没出现在同一条 SQL 的 `from` / `join` 中 | 改用 `@*()` 或补上 join |
| 分页结果不对或 SQL 报错 | `@PageQuery` 的参数名与 `@Param` 不一致（默认 `page`） | 对齐两处名字 |
| 翻译后的 SQL 语法错误 | 写法超出该方言的翻译能力 | 用 `DebugListener` 打印最终 SQL 确认 |
| 编译报错：找不到类/方法 | 用了已删除或改名的 API | 对照下表 |
| `between字段类型必须是集合或数组` | `BetweenCondition` 的字段类型不合法 | 改成 `List` / 数组，且长度必须为 2 |
| 插件没生效（租户/逻辑删除） | 表类里没有用 `@Column` 注册对应列，`isTenant` / `isLogic` 默认返回 `false` | 补上列定义 |
| Mapper 注入失败 | `mapperPackages` 未扫描到 `@Mapper` 接口 | 检查配置或注册 `ConfigurationBean` |

## 已删除 / 改名的 API

旧文档、旧博客里常见但**当前 1.4.3 源码中不存在**的写法：

| 旧写法 | 现状 |
| --- | --- |
| `@FlexAPT` | 改为 `@EnableFlexAPT` |
| `@Ignore` / `@EasyFetch` | v1.4.0 已删除 |
| `FlexChainMapper`、flexchain | v1.4.0 已删除，统一用 `FlexMapper.execute(...)` |
| `Query` / `Update` / `Delete` / `Insert` 类型 | 改为 `QueryDef` / `UpdateDef` / `DeleteDef` / `InsertDef` |
| `FlexMapper.update/insert/delete(...)` | 统一为 `execute(...)` 重载 |
| `ToMYSQL` | 正确类名 `ToMySQL` |
| `groupId: com.dream-orm` | `io.github.dream-orm` |
| `@Column.typeHandler` | 不存在，用 `TypeHandlerFactory` |
| `@Unique` | 改为 `@NotExist` |
| `@Sort(order = 1)` | `@Sort` 只有 `column` 与 `value(Order)` |
| `ZeroWrapper` / `UserWrapper` / `DateWrapper` | 不存在，只有 `DefaultWrapper`，可自定义 `Wrapper` |
| `@Fetch(fast = ...)` / `@Fetch(sql = ...)` | 属性是 `value` 与 `reuse` |
| `ExtendCache` | 不存在，两级索引在 `MemoryCache` 内 |
| `@IgnoreTenant`、`ShardInject` | 不存在；分别用 `TenantHandler.isTenant(...)`、`ShardListener` |
| `injectFactory.injects(...)` | 改为 `addInjects(Inject...)` |
| `selectTree` / tree 查询 | v1.4.2 已删除 |
| `Condition.getCondition(String, String, String)` | 改为 `getCondition(String column, Field field)` |

## 性能相关

- 压测时关闭 `DebugListener`，避免日志输出干扰；
- 二级缓存默认关闭、session 级缓存默认开启，对比测试时统一开关，见 [缓存](/plugin/cache)；
- 分页要分别统计 COUNT 查询与数据查询；
- 历史性能数据见 [性能对比](/guide/benchmark)。

## 还没解决？

带上 `DebugListener` 打印的最终 SQL、参数、实体类定义与配置项，到 [交流群](/guide/exchange) 或 GitHub issue 反馈。
