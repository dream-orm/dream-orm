---
description: "SQL 方言翻译的原则、注入与翻译的先后关系、渲染示例、扩展函数库与排查方法。"
---

# 方言与 SQL 翻译

> **一条原则：所有 SQL 一律按 MySQL 语法书写。**

包括 `@Sql` 注解、`@Fetch` 子查询、`@Provider` 动态返回的 SQL，以及链式 API 生成的语句。框架先把它们编译成抽象树，再由 `DialectFactory` 交给 `ToSQL` 渲染成目标数据库 SQL。方言类清单与配置方式见 [支持的数据库](/guide/database)。

完整语句范围见 [MySQL 风格 SQL 兼容](/reference/sql-compatibility)，各方言功能边界见 [方言兼容矩阵](/reference/dialect-matrix)。

## 顺序很重要

```text
CompileFactory 编译  →  InjectFactory 注入插件  →  ToSQL 翻译  →  执行
```

两个直接结论：

1. **插件注入的是 MySQL 语法的抽象树节点**，翻译器统一处理它们，因此租户条件、逻辑删除条件、分页节点在所有方言下都成立。
2. **`DebugListener` 打印的是翻译后的最终 SQL**，这是判断问题属于「注入」还是「翻译」的分界线。

## 翻译示例

以 `ToPostgreSQL` 为例（源码输出为大写关键字，此处保留实际形态）：

| 抽象树节点 | 渲染结果 |
| --- | --- |
| `GroupConcatStatement` | `STRING_AGG(CAST(x AS TEXT), ',')` |
| `CastTypeStatement.CharCastStatement` | `CAST(x AS VARCHAR)` |
| `IfNullStatement` | `COALESCE(a, b)` |
| `LimitStatement`（`limit 0,10`） | `LIMIT 10 OFFSET 0` |
| 反引号标识符 | 双引号 `"name"` |

```sql
-- 你写的
select group_concat(cast(x as char)), ifnull(a, b) from `account` limit 0, 10

-- PostgreSQL 实际执行
SELECT STRING_AGG(CAST(x AS TEXT), ','), COALESCE(a, b) FROM "account" LIMIT 10 OFFSET 0
```

::: warning 不要写目标库方言
`string_agg`、`::varchar`、`rownum` 这类写法不认识 MySQL 语法的解析器，也不会被「翻译回来」。跨库写法统一交给方言类处理。
:::

## 不翻译的场景

| 需求 | 做法 |
| --- | --- |
| 整个应用都不要翻译 | `dream.toSQL: com.dream.antlr.sql.ToNativeSQL` |
| 个别语句要下发数据库特有语法 | 使用 `JdbcMapper`（见[原始 SQL](/usage/jdbc)），SQL 原样下发 |
| 新增一种数据库 | 继承 `ToPubSQL` 覆写 `toString(XXXStatement)`，再注册为 `ToSQL` Bean 或写进 `dream.toSQL` |

## 扩展函数库

链式 API 的函数来自 `FunctionDef`（124 个不同静态方法名、266 个公开静态重载），包括字符串、数值、日期、JSON、聚合和窗口函数。窗口规格由 `WindowDef` 与 `ColumnDef.over(...)` 组合，并使用同一套方言能力检查。需要增加自定义 SQL 函数渲染时，可以通过 `dream.myFunctionFactory` 指定 `MyFunctionFactory` 实现类的全类名，或注册同类型 Bean 覆盖默认的 `DefaultMyFunctionFactory`。完整写法见 [链式操作 Flex](/usage/flex)，函数清单与方言映射见 [SQL 函数参考](/reference/sql-functions)。

`@函数`（`@?`、`@foreach`、`@*` 等）由 `InvokerFactory` 注册，内置 13 个，见 [内置 @函数](/reference/functions)。

## 方言类选择

| 目标数据库 | 方言类 |
| --- | --- |
| MySQL | `ToMySQL` |
| SQLite | `ToSQLite` |
| PostgreSQL | `ToPostgreSQL` |
| Oracle 12c+ | `ToOracle` |
| Oracle 11g | `ToOracle11` |
| SQL Server 2012+ | `ToSQLServer` |
| SQL Server 2008 | `ToSQLServer08` |
| 达梦 | `ToDM` |
| ClickHouse | `ToClickHouse` |
| Doris | `ToDoris` |
| StarRocks | `ToStarRocks` |
| IoTDB | `ToIoTDB` |
| TDengine | `ToTdEngine` |

配置：

```yaml
dream:
  toSQL: com.dream.antlr.sql.ToPostgreSQL
```

或注册 Bean：

```java
@Bean
public ToSQL toSQL() {
    return new ToPostgreSQL();
}
```

自定义 `DialectFactory` 的优先级高于 `ToSQL` Bean 和 `dream.toSQL`，见 [配置项总表](/reference/config)。

## 方言翻译原则

1. **源 SQL 统一使用 MySQL 风格**；
2. **先语义检查，后输出 SQL**；
3. **无法无损转换时明确抛 `AntlrException`**；
4. **不通过字符串正则替换做翻译**；
5. **函数、分页、标识符、NULL 语义都由 AST 渲染处理**。

因此不要写：

```sql
select string_agg(name, ',') from account
```

而应写可移植的 MySQL 形式：

```sql
select group_concat(name) from account
```

PostgreSQL 方言会把它转换为 `STRING_AGG(CAST(name AS TEXT), ',')`，其他方言再按自身能力翻译。

## 方言边界示例

### MySQL UPSERT

```sql
insert into account(id,name) values(@?(id),@?(name))
on duplicate key update name=@?(name)
```

- MySQL 保留 UPSERT；
- 非 MySQL 方言无法统一表达 `ON DUPLICATE KEY UPDATE`，渲染阶段拒绝。

### 命名窗口

```sql
select sum(amount) over(w)
from account
window w as (order by created_at)
```

- 支持命名窗口的方言正常输出；
- Doris、StarRocks、不支持命名窗口的目标方言在渲染阶段拒绝。

### 窗口帧

```sql
sum(amount) over(
  order by created_at
  groups between current row and 1 following
)
```

PostgreSQL、SQLite 支持 `GROUPS`；MySQL、Doris、StarRocks 等方言明确拒绝。

## 新增数据库方言

一般按以下步骤实现：

1. 新建 `ToMyDatabase extends ToPubSQL`；
2. 覆写目标库特殊函数、标识符、分页、类型转换；
3. 对无法表达的能力覆写 `check*` 方法并抛出 `AntlrException`；
4. 在 `getName()` 返回方言名称；
5. 在测试中增加正向翻译、边界拒绝和参数顺序测试。

示例结构：

```java
public class ToMyDatabase extends ToPubSQL {
    @Override
    public String getName() {
        return "MyDatabase";
    }

    @Override
    protected String toString(
            FunctionStatement.LengthStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return "MY_LENGTH("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")";
    }
}
```

配置后即可进入统一执行链：

```yaml
dream:
  toSQL: com.example.dialect.ToMyDatabase
```

## 方言测试建议

每种方言至少覆盖：

- 标识符：字段、表、别名；
- 字符串、数值、日期函数；
- NULL 语义；
- JOIN / UNION / GROUP BY / HAVING；
- 分页与排序；
- 参数绑定顺序；
- 支持能力的正向输出；
- 不支持能力的明确拒绝。

测试入口和写法见 [测试指南](/guide/testing) 与 [方言兼容矩阵](/reference/dialect-matrix)。

## 排查流程

```text
① 打开 DebugListener，看最终 SQL 与参数
② 确认插件的注入结果（租户/逻辑删除/分页条件是否符合预期）
③ 确认方言渲染结果（函数、分页、引号是否被正确改写）
```

```yaml
dream:
  listeners:
    - com.dream.drive.listener.DebugListener
```

## 相关

- [支持的数据库](/guide/database)
- [MySQL 风格 SQL 兼容](/reference/sql-compatibility)
- [方言兼容矩阵](/reference/dialect-matrix)
- [SQL 函数参考](/reference/sql-functions)
- [架构与执行链路](/guide/architecture)
- [Listener 与 SQL 日志](/observe/listener)
- [最佳实践与常见问题](/question/)
