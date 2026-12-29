---
description: "MySQL 风格 SQL 跨库翻译参考：支持范围、常用语法、函数映射、目标版本差异、拒绝场景与验证方法。"
---

# MySQL 语法如何翻译到其他数据库

dream-orm 的应用代码统一写 MySQL 风格 SQL，执行前再由目标方言类翻译。因此“MySQL 支持某段语法”和“其它数据库能执行翻译结果”是两个不同问题。

这一篇给出一套快速判断方法：哪些写法可以跨库，哪些会被改写，哪些会明确拒绝，以及函数和目标数据库版本还会带来哪些限制。

## 1. 先分清四层能力

一段 SQL 最终能否运行，要依次通过下面四层：

| 层级 | 需要确认什么 |
| --- | --- |
| MySQL 风格解析 | `ExprReader` 是否能识别该语法并生成抽象树 |
| 插件处理 | 租户、逻辑删除、分页等插件是否能正确处理该抽象树 |
| 目标方言渲染 | 目标 `ToSQL` 能否转换，或是否明确拒绝 |
| 数据库执行 | 目标数据库及版本是否真的支持最终 SQL |

所以“列表中有这个函数”通常只表示 dream-orm 拥有专门解析和翻译逻辑，不表示每个目标数据库都能无损执行它。

## 2. 兼容结果怎么读

文档中的兼容矩阵使用四种结果：

| 标记 | 含义 | 示例 |
| --- | --- | --- |
| 支持 | 保留原语法，或目标方言原生支持该能力 | MySQL 保留 `ON DUPLICATE KEY UPDATE` |
| 转换 | dream-orm 改写为目标数据库的等价结构 | `IFNULL` 转为 PostgreSQL 的 `COALESCE` |
| 拒绝 | 无法保证语义一致，渲染阶段抛出 `AntlrException` | SQL Server 拒绝 MySQL 多表 UPDATE |
| 部分 | 只支持某个子集，必须继续查看详细条件 | SQLite 的窗口和聚合能力受版本影响 |

框架不会把无法准确翻译的语句静默降级成普通 SQL。报错通常是保护行为，避免应用启动后才发现数据库执行失败。

## 3. 一条完整 SQL 的翻译

下面这条查询使用标识符、别名、NULL 函数、排序和 MySQL 分页：

```sql
SELECT `a`.`name`, IFNULL(`a`.`age`, 0)
FROM `account` AS `a`
WHERE `a`.`status` = 1
ORDER BY `a`.`age` DESC
LIMIT 5, 10;
```

这段 SQL 表示跳过前 5 行，再读取 10 行。

### PostgreSQL

`ToPostgreSQL` 会完成四类转换：

- 反引号转为双引号；
- `IFNULL` 转为 `COALESCE`；
- `LIMIT 5,10` 转为 `LIMIT 10 OFFSET 5`；
- 保持 WHERE、排序和参数语义不变。

```sql
SELECT "a"."name", COALESCE("a"."age", 0)
FROM "account" AS "a"
WHERE "a"."status" = 1
ORDER BY "a"."age" DESC
LIMIT 10 OFFSET 5;
```

### 各数据库的主要差异

| 目标 | NULL 函数 | 分页结果 | 标识符 |
| --- | --- | --- | --- |
| MySQL | `IFNULL` | 保留 `LIMIT 5,10` | 反引号 |
| SQLite | `IFNULL` | `LIMIT 10 OFFSET 5` | 双引号 |
| PostgreSQL | `COALESCE` | `LIMIT 10 OFFSET 5` | 双引号 |
| Oracle 12c+ | `NVL` | `OFFSET 5 ROWS FETCH NEXT 10 ROWS ONLY` | 双引号 |
| Oracle 11g | `NVL` | 派生表加 `ROWNUM` | 双引号 |
| SQL Server 2012+ | `ISNULL` | `OFFSET 5 ROWS FETCH NEXT 10 ROWS ONLY` | 双引号 |
| 达梦 | `IFNULL` | 保留 `LIMIT 5,10` | 双引号 |
| ClickHouse | `IFNULL` | 保留 `LIMIT 5,10` | 双引号 |

生成结果与具体字符串由方言实现和处理器顺序决定。排查时应以 `DebugListener` 输出的最终 SQL 为准，不要只根据源码猜测。

## 4. 常用函数怎么映射

最常用的便携函数是 `CHAR_LENGTH`、`LOWER`、`UPPER`、`SUBSTR`、`INSTR` 和 `IFNULL`。框架为这些函数准备了专门节点，因此可以按目标数据库改写。

以 `CHAR_LENGTH(name)` 和 `INSTR(name, 'a')` 为例：

| 目标 | `CHAR_LENGTH` | `INSTR` |
| --- | --- | --- |
| MySQL | `CHAR_LENGTH(name)` | `INSTR(name,'a')` |
| SQLite | `LENGTH(CAST(name AS TEXT))` | `INSTR(name,'a')` |
| PostgreSQL | `LENGTH(CAST(name AS TEXT))` | `STRPOS(name,'a')` |
| Oracle | `LENGTH(name)` | `INSTR(name,'a')` |
| SQL Server | `LEN(CONVERT(NVARCHAR(MAX),name)+'x')-1` | `CHARINDEX('a',name)` |
| 达梦 | `LENGTH(name)` | `INSTR(name,'a')` |
| ClickHouse | `CHAR_LENGTH(name)` | `positionUTF8(name,'a')` |

SQL Server 计算字符长度时额外追加并移除一个字符，是为了保持 MySQL 对尾随空格的计数语义。虽然生成表达式更长，但目的不是“写成目标库同名函数”，而是保持相同结果。

### 聚合字符串

`GROUP_CONCAT` 会根据目标方言转换为对应能力：

```sql
SELECT GROUP_CONCAT(`name` ORDER BY `id` DESC SEPARATOR '|')
FROM `account`;
```

常见的函数名对应关系是：

| 目标 | 使用的能力 |
| --- | --- |
| MySQL | `GROUP_CONCAT` |
| SQLite | `GROUP_CONCAT` |
| PostgreSQL | `STRING_AGG` |
| Oracle | `LISTAGG ... WITHIN GROUP` |
| SQL Server 2017+ | `STRING_AGG ... WITHIN GROUP` |
| 达梦 | `LISTAGG ... WITHIN GROUP` |
| ClickHouse | `arrayStringConcat` 与聚合数组表达式 |

这类函数不只是改名字。`DISTINCT`、`ORDER BY`、分隔符、排序方向是否同时出现，都会影响目标数据库能否无损表达。例如 Oracle、SQL Server 和达梦会拒绝当前无法保证语义的 `GROUP_CONCAT(DISTINCT ...)`，PostgreSQL 会拒绝同时使用 `DISTINCT` 与 `ORDER BY` 的组合。

### 日期函数

MySQL 的动态间隔：

```sql
SELECT DATE_ADD(`created_at`, INTERVAL @arg(days) DAY)
FROM `account`;
```

会按目标方言改写：

- PostgreSQL：转换为日期表达式与 `INTERVAL`；
- SQL Server：转换为 `DATEADD`；
- Oracle / 达梦：转换为 `NUMTODSINTERVAL`；
- SQLite：使用对应的日期调整表达式；
- ClickHouse：使用自己支持的日期运算表达。

`DATE_FORMAT` 和 `STR_TO_DATE` 只能在格式字符串为字面量时进行安全转换。`DATE_FORMAT(d, pattern)` 这类动态格式在 PostgreSQL、Oracle、SQL Server、达梦等方言中会明确拒绝，因为渲染阶段无法确认目标格式与 MySQL 格式完全等价。

## 5. 哪些语法可以直接跨库

下面这些核心查询结构覆盖大多数业务 SQL，各关系型方言都有实现：

```sql
SELECT
  `dept_id`,
  COUNT(*) AS `total`,
  SUM(`amount`) AS `amount_sum`
FROM `account`
WHERE `status` = @arg(status)
GROUP BY `dept_id`
HAVING COUNT(*) > 0
ORDER BY `amount_sum` DESC
LIMIT @arg(offset), @arg(size);
```

可优先使用的能力包括：

- 标准 `SELECT`、`FROM`、`JOIN ... ON`、`WHERE`、`GROUP BY`、`HAVING`、`ORDER BY`；
- 标准 `INSERT ... VALUES`、`UPDATE`、`DELETE`；
- `UNION`、`UNION ALL`；
- `COALESCE`、`NULLIF`、`CASE WHEN`；
- 常用字符串、数值、聚合和日期函数；
- 有专门映射的窗口函数和分页；
- 常见 `CREATE TABLE`、列类型、自增、索引与约束。

这里的“可优先使用”不代表不用测试。目标数据库版本、数据类型和索引仍可能影响执行计划，业务必须用真实数据库做集成验证。

## 6. 哪些会转换但不能完全照搬 MySQL

### `<=>`、正则与位运算

MySQL 的空安全等值 `<=>` 在 SQLite 和 PostgreSQL 有转换，但 Oracle、SQL Server、达梦和 ClickHouse 会拒绝。`DIV`、`REGEXP`、`XOR` 也只有部分方言能够表达。

跨库业务优先写成标准比较和 CASE，或者把目标数据库限制为已验证的方言。

### 分页

所有方言都针对 MySQL 分页做了转换，但 Oracle 11g 与 SQL Server 2008 使用旧式派生表算法。面向两个版本区间时，应分别选择：

- Oracle 12c+：`ToOracle`
- Oracle 11g：`ToOracle11`
- SQL Server 2012+：`ToSQLServer`
- SQL Server 2008：`ToSQLServer08`

选择过新的方言类，可能在旧数据库上生成无法执行的 `OFFSET ... FETCH`。

### DDL

常见列类型、主键、唯一约束、索引和自增会转换。但 MySQL 的 `ENGINE`、`CHARSET`、`UNSIGNED`、`ZEROFILL`、列位置、全文索引、空间索引、分区和 `ON UPDATE` 等能力可能在其他数据库中没有等价写法。

框架会保留能表达的语义，拒绝无法无损表达的修饰，不会假装这些属性已经生效。详细规则见 [DDL 语法与类型映射](/reference/ddl)。

## 7. 哪些只适合 MySQL

下面这些语法可以在 MySQL 方言中保留，但非 MySQL 方言通常会拒绝：

- `ON DUPLICATE KEY UPDATE`；
- MySQL 多表 `UPDATE`、多表 `DELETE`、它们的 `ORDER BY` / `LIMIT`；
- `REPLACE` 的 MySQL 修饰符和 `SET` 扩展；
- `LOAD DATA INFILE`；
- `SELECT ... INTO OUTFILE` / `DUMPFILE`；
- MySQL optimizer hint 和版本化注释；
- MySQL 查询修饰符与 `STRAIGHT_JOIN`；
- `MATCH(...) AGAINST(...)`；
- `JSON_TABLE`、`JSON_VALUE` 等只有 MySQL 方言完整表达的能力；
- 表分区、MySQL 表选项和部分全文/空间索引语法。

如果项目必须支持多个数据库，不要让核心业务依赖这些语法。确实只需要在某个数据库执行时，为对应入口建立隔离边界。

## 8. 未知函数为什么不会被自动翻译

解析器遇到没有专门节点的函数时，会把它作为通用函数保留：

```sql
SELECT JSON_MERGE_PATCH(`base_payload`, `patch_payload`)
FROM `account`;
```

MySQL 方言会原样输出该函数。PostgreSQL 方言不会猜测它是否应转换为 JSONB 操作符或某个 PostgreSQL 函数，因为两个数据库在 NULL、冲突合并和参数顺序上的语义可能不同。

因此需要区分：

| 函数类型 | 跨库结果 |
| --- | --- |
| 拥有专门 AST 和方言实现的函数 | 转换为目标数据库表达式，或在无法保证语义时拒绝 |
| 未知通用函数 | 保留原函数名和参数 |
| `JdbcMapper` 中的 SQL | 不解析、不翻译，直接交给目标数据库 |

未知函数能在 MySQL 执行，不代表在其他数据库也能执行。跨库前应查看 [SQL 函数映射](/reference/sql-functions)，并为业务函数补契约测试。

## 9. 正确写法与错误写法

### 正确：始终写 MySQL 风格

```sql
SELECT IFNULL(`name`, 'unknown')
FROM `account`;
```

PostgreSQL 方言会生成 `COALESCE`，SQL Server 会生成 `ISNULL`，Oracle 会生成 `NVL`。

### 错误：在公共业务代码中写目标库语法

```sql
-- 错误：PostgreSQL 写法
SELECT COALESCE("name", 'unknown')
FROM "account";
```

这段 SQL 即使能在 PostgreSQL 中运行，也不会自动反向翻译给 Oracle 或 SQL Server。只针对单个数据库的 SQL 应使用 `JdbcMapper`，或在对应的方言扩展中明确实现。

## 10. 如何选择方言类

| 目标数据库 | 方言类 | 选择条件 |
| --- | --- | --- |
| MySQL / MariaDB | `ToMySQL` | 默认 |
| SQLite | `ToSQLite` | 建议 3.44+ |
| PostgreSQL | `ToPostgreSQL` | 当前基线能力 |
| Oracle | `ToOracle` | 12c+ |
| Oracle | `ToOracle11` | 11g 及更早 |
| SQL Server | `ToSQLServer` | 2012+，部分函数要求 2017+ |
| SQL Server | `ToSQLServer08` | 2008 |
| 达梦 | `ToDM` | 当前达梦适配 |
| ClickHouse | `ToClickHouse` | 注意函数版本与聚合语义 |

Spring Boot 中可通过配置指定：

```yaml
dream:
  toSQL: com.dream.antlr.sql.ToPostgreSQL
```

也可以注册 `ToSQL` Bean：

```java
@Bean
public ToSQL toSQL() {
    return new ToPostgreSQL();
}
```

选择规则和优先级见[支持的数据库](/guide/database)。

## 11. 发布前怎么验证

建议按下面的顺序验证一段跨库 SQL：

1. 在公共代码中只写 MySQL 风格 SQL；
2. 为目标数据库选择正确方言类和版本；
3. 打开 [DebugListener](/observe/listener)，检查最终 SQL、标识符和参数顺序；
4. 检查该语法是否出现在[方言兼容矩阵](/reference/dialect-matrix)的拒绝项中；
5. 使用真实目标数据库，而不是只用 MySQL 验证；
6. 对不可无损转换的函数准备替代写法或 `JdbcMapper` 分支。

项目已有跨库 SQL 时，可以在集成测试中准备 PostgreSQL、Oracle、SQL Server 等容器，将同一段 MySQL 风格 SQL 分别执行并比较结果。

## 12. 应该去哪里查

| 想确认的问题 | 查看页面 |
| --- | --- |
| 某段 MySQL 风格 SQL 能否解析 | [MySQL 语法与支持范围](/reference/sql-compatibility) |
| 某类语句在某个数据库是支持、转换还是拒绝 | [方言兼容矩阵](/reference/dialect-matrix) |
| 某个函数会转换成什么 | [SQL 函数映射](/reference/sql-functions) |
| 建表、改表和类型如何转换 | [DDL 语法与类型映射](/reference/ddl) |
| 方言类怎么配置 | [支持的数据库](/guide/database) |
| 抽象树和翻译机制 | [方言与 SQL 翻译](/core/dialect) |

下一篇可以继续阅读[方言与 SQL 翻译](/core/dialect)，了解自定义函数节点和方言扩展方式。
