---
description: "dream-orm 支持的数据库、方言类清单、方言配置优先级与自定义方言方法。"
---

# 支持的数据库

所有 SQL 都按 **MySQL 语法**书写，运行期由方言类把抽象树渲染成目标库语句。方言类清单如下：

| 数据库 | 方言类 | 说明 |
| --- | --- | --- |
| MySQL / MariaDB | `com.dream.antlr.sql.ToMySQL` | 默认方言 |
| Apache Doris | `com.dream.antlr.sql.ToDoris` | 继承 `ToMySQL`，支持分析查询子集 |
| StarRocks | `com.dream.antlr.sql.ToStarRocks` | 继承 `ToMySQL`，独立声明分析查询子集与语法差异 |
| SQLite | `com.dream.antlr.sql.ToSQLite` | 标识符、分页、函数、日期、JSON 与 DML 翻译 |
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

方言类清单只说明“存在哪些实现”；目标库是否支持某类语句、哪些语法会被转换或拒绝，请查阅 [方言兼容矩阵](/reference/dialect-matrix) 和 [DDL 语句](/reference/ddl)。

SQL Server 的 `ToSQLServer` 使用 2012+ 的 `OFFSET ... FETCH` 分页；`DATE_FORMAT` 等格式化函数依赖 SQL Server 2012+ 的 `FORMAT`，`GROUP_CONCAT` 和 `CONCAT_WS` 依赖 SQL Server 2017+ 的 `STRING_AGG` / `CONCAT_WS`，`DROP ... IF EXISTS` DDL 依赖 SQL Server 2016+。面向 SQL Server 2008 时使用 `ToSQLServer08`，该方言会关闭这些更高版本能力。ClickHouse 的 `STR_TO_DATE` 依赖 23.3+ 的 `parseDateTime`。

`ToSQLite` 建议使用 SQLite 3.44+：JSON 路径运算符需要 3.38+，`RIGHT JOIN` / `FULL JOIN` 需要 3.39+，`GROUP_CONCAT(... ORDER BY ...)` 需要 3.44+，DDL 的 `RENAME COLUMN` / `DROP COLUMN` 分别需要 3.25+ / 3.35+。数学函数翻译依赖 SQLite 启用 `SQLITE_ENABLE_MATH_FUNCTIONS`，`org.xerial:sqlite-jdbc` 当前发行包已包含该能力。

`ToDoris` 和 `ToStarRocks` 建议分别面向 Doris 2.1+ 与 StarRocks 3.5+。它们默认支持查询、非递归 CTE、普通窗口、集合运算和基础 DML，但不会默认放开查询锁、MySQL UPSERT、`REPLACE`、`LOAD DATA`、MySQL hint 等分析库缺少事务或语法保证的能力。基础 `UPDATE` / `DELETE` 是否可执行仍取决于目标表模型和 Key 类型；DDL 只开放数据库级语句、单表删除和截断，MySQL 式建表/改表/索引需直接使用分析库原生 DDL。

基类关系：

```text
ToSQL (abstract)
└── ToNativeSQL
    └── ToPubSQL (abstract) ── 自定义方言继承这里
        ├── ToMySQL
        │   ├── ToDoris
        │   └── ToStarRocks
        ├── ToSQLite
        ├── ToPostgreSQL
        ├── ToOracle / ToOracle11
        ├── ToSQLServer / ToSQLServer08
        ├── ToDM
        ├── ToClickHouse
        ├── ToTdEngine
        └── ToIoTDB
```

::: warning
MySQL 方言类名是 `ToMySQL`，请按此大小写配置。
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
`dialectFactory(ToSQL)` 这个自动装配 Bean 也带 `@ConditionalOnMissingBean`。注册自定义 `DialectFactory` 后，自动装配的 `ToSQL` Bean 与 `dream.toSQL` 都不再参与装配。
:::

## 翻译是语句级的

以 `ToPostgreSQL` 为例，以下均由抽象树节点渲染，而非字符串匹配：

| MySQL 写法 | 渲染结果 |
| --- | --- |
| `group_concat(x)` | `STRING_AGG(CAST(x AS TEXT), ',')` |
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
- [方言兼容矩阵](/reference/dialect-matrix)
- [MySQL 风格 SQL 兼容](/reference/sql-compatibility)
- [DDL 语句](/reference/ddl)
- [SQL 函数参考](/reference/sql-functions)
- [TDengine 时序库](/expand/tdengine)
- [Apache IoTDB 表模型](/expand/iotdb)
- [配置项总表](/reference/config)
