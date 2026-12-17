---
description: "dream-orm 支持的数据库、方言类清单、方言配置优先级与自定义方言方法。"
---

# 支持的数据库

所有 SQL 都按 **MySQL 语法**书写，运行期由方言类把抽象树渲染成目标库语句。方言类清单如下（以 1.4.3 源码为准）：

| 数据库 | 方言类 | 说明 |
| --- | --- | --- |
| MySQL / MariaDB | `com.dream.antlr.sql.ToMySQL` | 默认方言 |
| PostgreSQL | `com.dream.antlr.sql.ToPostgreSQL` | 函数、类型、limit、引号全套翻译 |
| Oracle 12c+ | `com.dream.antlr.sql.ToOracle` | 12c 及以上分页语法 |
| Oracle 11 及更早 | `com.dream.antlr.sql.ToOracle11` | 继承 `ToOracle`，改用旧分页 |
| SQL Server 2012+ | `com.dream.antlr.sql.ToSQLServer` | 新版分页 |
| SQL Server 2008 | `com.dream.antlr.sql.ToSQLServer08` | 继承 `ToSQLServer`，旧分页 |
| 达梦 | `com.dream.antlr.sql.ToDM` | 国产库适配 |
| ClickHouse | `com.dream.antlr.sql.ToClickHouse` | 分析型库适配 |
| TDengine | `com.dream.tdengine.sql.ToTdEngine` | 位于 `dream-orm-tdengine` 模块 |
| Apache IoTDB（表模型） | `com.dream.antlr.sql.ToIoTDB` | 内置于 `dream-orm-antlr`，见[使用说明](/expand/iotdb) |
| 不翻译 | `com.dream.antlr.sql.ToNativeSQL` | SQL 原样输出 |

基类关系：

```text
ToSQL (abstract)
└── ToNativeSQL
    └── ToPubSQL (abstract) ── 自定义方言继承这里
        ├── ToMySQL / ToPostgreSQL / ToOracle / ToDM / ToSQLServer / ToClickHouse / ToTdEngine / ToIoTDB
        ├── ToOracle11 extends ToOracle
        └── ToSQLServer08 extends ToSQLServer
```

::: warning
类名是 `ToMySQL`，不是 `ToMYSQL`。旧文档与部分示例注释里的 `ToMYSQL` 是错误拼写。
:::

## 配置方言

三种方式，**实际优先级**由 `@ConditionalOnMissingBean` 决定：

```text
自定义 DialectFactory Bean  >  自定义 ToSQL Bean  >  dream.toSQL 配置  >  默认 ToMySQL
```

```java
// 方式一：注册 ToSQL Bean（推荐）
@Bean
public ToSQL toSQL() {
    return new ToPostgreSQL();
}
```

```yaml
# 方式二：配置文件写全类名
dream:
  toSQL: com.dream.antlr.sql.ToPostgreSQL
```

```java
// 方式三：完全接管翻译工厂（会绕过上面两种方式）
@Bean
public DialectFactory dialectFactory() {
    DefaultDialectFactory factory = new DefaultDialectFactory();
    factory.setToSQL(new ToPostgreSQL());
    return factory;
}
```

::: info
因为 `dialectFactory(ToSQL)` 这个自动装配 Bean 也带 `@ConditionalOnMissingBean`，一旦你注册了自己的 `DialectFactory`，`ToSQL` Bean 与 `dream.toSQL` 就都不再参与装配。这就是旧文档说「工厂配置会让配置文件失效」的原因。
:::

## 翻译是语句级的

以 `ToPostgreSQL` 为例，以下均由抽象树节点渲染，而非字符串匹配：

| MySQL 写法 | 渲染结果 |
| --- | --- |
| `group_concat(x)` | `STRING_AGG(x, ',')` |
| `cast(x as char)` | `CAST(x AS VARCHAR)` |
| `ifnull(a, b)` | `COALESCE(a, b)` |
| `find_in_set(?, col)` | 由方言改写为等价表达式 |
| `limit 0, 10` | `LIMIT 10 OFFSET 0` |
| `` `col` `` | `"col"` |

## 自定义方言

继承 `com.dream.antlr.sql.ToPubSQL`，覆写需要改写的 `toString(XXXStatement)` 方法，然后按上面的方式注册：

```java
public class ToMyDatabase extends ToPubSQL {
    @Override
    public String toString(LimitStatement statement) throws AntlrException {
        // 按目标库语法渲染分页
        return ...;
    }
}
```

::: tip 只写 MySQL 语法
包括 `@Sql`、`@Fetch`、`@Provider` 返回的 SQL 在内，都不要写 `string_agg`、`::varchar` 这类目标库特有语法 —— 翻译器不认识它们，也不会帮你转回来。
:::

## 相关

- [方言与 SQL 翻译](/core/dialect)
- [TDengine 时序库](/expand/tdengine)
- [Apache IoTDB 表模型](/expand/iotdb)
- [配置项总表](/reference/config)
