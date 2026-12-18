---
description: "dream-orm 各 SQL 节点在 MySQL、SQLite、PostgreSQL、Oracle、SQL Server、达梦、ClickHouse、Doris、StarRocks 与时序方言中的输出边界。"
---

# 方言兼容矩阵

dream-orm 的基本策略是：**能无损改写就改写，不能保证语义就报错。** 矩阵中的“转换”表示目标方言会改写语法；“拒绝”表示渲染阶段抛出 `AntlrException`，不会生成可能执行错误的 SQL。

图例：

- **支持**：保持语法，或直接属于目标方言的能力。
- **转换**：改写为目标数据库的等价语法。
- **拒绝**：当前方言不支持，明确报错。
- **部分**：仅时序库支持的子集，详见对应方言页面。

## 语句兼容矩阵

| 能力 | MySQL | SQLite | PostgreSQL | Oracle | SQL Server | 达梦 | ClickHouse | 时序方言 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| 核心 SELECT / JOIN / WHERE / ORDER BY | 支持 | 支持 | 支持 | 支持 | 支持 | 支持 | 支持 | 部分 |
| `NATURAL JOIN` | 支持（`FULL` 除外） | 支持 | 支持 | 支持 | 拒绝 | 拒绝 | 支持 | 拒绝 |
| `JOIN ... USING(column)` | 支持 | 支持 | 支持 | 支持 | 拒绝 | 拒绝 | 支持 | 拒绝 |
| 核心 INSERT / UPDATE / DELETE | 支持 | 支持 | 支持 | 支持 | 支持 | 支持 | 支持 | 部分 |
| `LIMIT offset,count` | 支持 | 转换 | 转换 | 转换 | 转换 | 支持 | 支持 | 部分 |
| `GROUP BY ... WITH ROLLUP` | 支持 | 拒绝 | 转换 | 转换 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| 递归 CTE `WITH RECURSIVE` | 支持 | 支持 | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| 命名窗口 `WINDOW w AS (...)` | 支持 | 部分 | 支持 | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `GROUPS` 窗口帧 | 拒绝 | 支持 | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `LATERAL` 派生表 | 支持 | 拒绝 | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `TABLE table ... LIMIT ...` | 转换 | 转换 | 转换 | 转换 | 转换 | 转换 | 转换 | 部分 |
| `VALUES ROW(...)` 表构造器 | 支持 | 拒绝 | 转换 | 拒绝 | 转换 | 拒绝 | 拒绝 | 拒绝 |
| `FOR SHARE` | 支持 | 拒绝 | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `FOR UPDATE OF table` | 支持 | 拒绝 | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `SKIP LOCKED` | 支持 | 拒绝 | 支持 | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `ON DUPLICATE KEY UPDATE` | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| MySQL INSERT 修饰符 / `SET` / 行别名 | 支持 | 部分 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `REPLACE INTO` | 支持 | 支持（基础形式） | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `REPLACE` 的 MySQL 修饰符 / `SET` | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| MySQL 多表 UPDATE / ORDER BY / LIMIT | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| MySQL 多表 DELETE / ORDER BY / LIMIT | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `PARTITION (...)` 表选择 | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `SELECT ... INTO` | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `LOAD DATA INFILE` | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| MySQL optimizer hint / 版本化注释 | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| MySQL SELECT 修饰符 / `STRAIGHT_JOIN` | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| 关系型 DDL（表、索引、数据库） | 支持 | 转换/部分 | 转换/部分 | 转换/部分 | 转换/部分 | 转换/部分 | 部分 | 拒绝 |

`TABLE` 简写本身会被解析成普通 `SELECT * FROM` 查询，因此只要目标方言支持基础查询和分页，就可以继续输出。

SQLite 支持 `OVER w`、`WINDOW w AS (...)` 和 `GROUPS` 窗口帧，但不支持在 `OVER (...)` 内继续继承基础命名窗口；`INSERT IGNORE` 会转换为 `INSERT OR IGNORE`，其他 MySQL 插入修饰符、行别名和 `ON DUPLICATE KEY UPDATE` 仍会明确拒绝。

## DDL 兼容

DDL 同样遵循“能无损转换就转换，否则明确拒绝”的策略。完整语法、类型映射和示例见 [DDL 语句](/reference/ddl)。

| 能力 | MySQL | SQLite | PostgreSQL | Oracle | SQL Server | 达梦 | ClickHouse | 时序方言 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `CREATE TABLE` 与常见列/约束 | 支持 | 转换 | 转换 | 转换 | 转换 | 转换 | 拒绝 | 拒绝 |
| 类型、自增与标识符转换 | 支持 | 转换 | 转换 | 转换 | 转换 | 转换 | 拒绝 | 拒绝 |
| `ALTER TABLE` | 支持 | 单动作/部分 | 转换/部分拒绝 | 转换/部分拒绝 | 单动作/部分拒绝 | 单动作/部分拒绝 | 拒绝 | 拒绝 |
| `CREATE / DROP INDEX` | 支持 | 转换 | 转换 | 转换 | 转换 | 转换 | 拒绝 | 拒绝 |
| `DROP TABLE` | 支持 | 单表 | 支持 | 单表 | 单表 | 单表 | 单表 | 拒绝 |
| `TRUNCATE TABLE` | 支持 | 拒绝，改用 `DELETE` | 支持 | 支持 | 支持 | 支持 | 支持 | 拒绝 |
| `CREATE / DROP DATABASE` | 支持 | 拒绝 | 支持 | 拒绝 | 支持 | 拒绝 | 支持 | 拒绝 |
| `CREATE TABLE ... LIKE` | 支持 | 拒绝 | 转换 `INCLUDING ALL` | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `CREATE TABLE ... AS SELECT` | 支持 | 支持 | 支持 | 支持 | 拒绝 | 支持 | 拒绝（建表被禁用） | 拒绝 |
| 表分区 `RANGE/LIST/HASH/KEY` | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `CREATE/ALTER/DROP VIEW` | 支持 | 部分 | 转换 | 转换 | 转换 | 转换 | 拒绝 | 拒绝 |
| 函数/表达式索引 | 支持 | 支持 | 支持 | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| 生成列 | 支持 | 转换 | 仅 `STORED` | 仅虚拟列 | 转换 `PERSISTED` | 拒绝 | 拒绝 | 拒绝 |
| `RENAME TABLE` / `RENAME INDEX` | 支持多表/原生 | 单表，索引拒绝 | `ALTER TABLE` / `ALTER INDEX` | 单表，`ALTER INDEX` | `sp_rename` 单动作 | 单表，`ALTER INDEX` | 拒绝 | 拒绝 |
| MySQL 表选项、全文/空间索引、列位置 | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |

补充说明：

- PostgreSQL、Oracle、SQL Server 和达梦会转换常见列类型与自增语法；`COMMENT`、`UNSIGNED`、`ZEROFILL`、`CHARACTER SET`、`COLLATE` 等 MySQL 列修饰不会静默丢弃。
- `DEFAULT`、`CHECK`、`ON UPDATE` 和生成列表达式使用 AST，会按目标方言转换函数和标识符。
- MySQL/Native 保留函数索引表达式、索引选项、`CHECK ENFORCED`、视图 CHECK OPTION 和分区定义；其他关系方言拒绝不能等价映射的 MySQL 专属部分。
- PostgreSQL 支持把 `MODIFY COLUMN` 拆分为 `ALTER COLUMN` 动作；PostgreSQL 的 `RENAME COLUMN` 不能与其它列动作合并，因此 `CHANGE COLUMN` 仍拒绝。
- SQL Server 的列、表、索引重命名通过 `EXEC sp_rename` 输出。
- PostgreSQL、Oracle 和达梦把 `ALTER VIEW` 转换为 `CREATE OR REPLACE VIEW`；SQL Server 保留 `ALTER VIEW`；SQLite 只支持普通创建和删除视图。
- SQLite 会把 `AUTO_INCREMENT` 改写为 `INTEGER PRIMARY KEY AUTOINCREMENT`，只支持单列整数主键自增。
- Oracle 11g 拒绝 `AUTO_INCREMENT`；Oracle、达梦拒绝外键 `ON UPDATE`。
- SQL Server `ToSQLServer08` 会关闭 2016 才引入的 `DROP ... IF EXISTS`。
- ClickHouse 建表必须显式声明 MergeTree 等引擎和排序键，因此只开放数据库 DDL、单表删除和截断，MySQL 式建表/改表/索引明确拒绝。
- DDL 的目标表和重命名涉及的旧/新表会进入扫描结果，执行后按表清理查询缓存。
- MySQL 8.4 与 PostgreSQL 16 的真实 DDL 行为由可选的 Testcontainers 集成测试验证。

## 表达式兼容矩阵

| 能力 | MySQL | SQLite | PostgreSQL | Oracle | SQL Server | 达梦 | ClickHouse | 时序方言 |
| --- | --- | --- | --- | --- | --- | --- | --- | --- |
| `<=>` | 支持 | 转换 | 转换 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `DIV` / `REGEXP` / `XOR` | 支持 | 部分 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `BINARY expr` / `COLLATE` | 支持 | 部分 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| JSON `->` / `->>` 运算符 | 支持 | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `CAST(... AS JSON)` | 支持 | 转换 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| MySQL 十六进制/位/字符集引导字面量 | 支持 | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| 组合 `INTERVAL` 单位 | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `SOUNDS LIKE` / `MEMBER OF` | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `ANY` / `SOME` / `ALL` 子查询比较 | 支持 | 拒绝 | 支持 | 支持 | 支持 | 支持 | 支持 | 按引擎能力 |

`ANY` / `SOME` / `ALL` 是标准比较语法，dream-orm 会保留原量词；目标数据库版本本身是否支持该写法仍需以数据库文档为准。

## 函数兼容矩阵

| 能力 | MySQL | SQLite | PostgreSQL | Oracle | SQL Server | 达梦 | ClickHouse |
| --- | --- | --- | --- | --- | --- | --- | --- |
| 字符串基础函数 | 支持 | 转换 | 转换 | 转换 | 转换 | 转换 | 转换 |
| 数值与聚合函数 | 支持 | 转换 | 转换 | 转换 | 转换 | 转换 | 转换 |
| 日期时间函数 | 支持 | 转换 | 转换 | 转换 | 转换 | 转换 | 转换 |
| `GROUP_CONCAT` | 支持 | 转换 | 转换 | 转换 | 转换 | 转换 | 转换 |
| `JSON_OBJECT` | 支持 | 支持 | 转换 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `JSON_ARRAY` | 支持 | 支持 | 转换 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `JSON_ARRAYAGG` | 支持 | 转换 | 转换 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `JSON_EXTRACT` / `JSON_UNQUOTE` | 支持 | 转换 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `JSON_TABLE` / `JSON_VALUE` | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `MATCH(...) AGAINST(...)` | 支持 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |

普通未知函数会保留函数名和参数。例如 `JSON_MERGE_PATCH(...)` 在 MySQL 中可以正常输出，但其他方言没有专门映射，是否可执行取决于目标数据库本身。完整说明见 [SQL 函数参考](/reference/sql-functions)。

### 函数语义边界

| 能力 | SQLite | PostgreSQL | Oracle | SQL Server | 达梦 | ClickHouse |
| --- | --- | --- | --- | --- | --- | --- |
| `CONCAT` 参数为 `NULL` 时返回 `NULL` | 转换 | 转换 | 转换 | 转换 | 转换 | 原生保持 |
| `CONCAT_WS` 跳过 `NULL`、分隔符为 `NULL` 时返回 `NULL` | 转换 | 原生保持 | 转换 | 2017+ 原生 | 转换 | 转换 |
| `FIND_IN_SET` 的 `NULL` / 空列表 / 逗号值语义 | 转换 | 转换 | 转换 | 转换 | 转换 | 转换 |
| `GROUP_CONCAT(DISTINCT ...)` | 支持 | 无排序时可转换 | 拒绝 | 拒绝 | 拒绝 | 无排序时可转换 |
| `GROUP_CONCAT(DISTINCT ... ORDER BY ...)` | 3.44+，不能同时指定分隔符 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `GROUP_CONCAT` 混合升降序 | 支持（3.44+） | 支持 | 支持 | 支持 | 支持 | 拒绝 |
| `DATE_FORMAT` / `STR_TO_DATE` 动态格式 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |
| `WEEKOFYEAR` ISO 周 | 转换 | 转换 | 转换 | 转换 | 转换 | 转换 |
| `TRUNCATE` 负数与负小数位 | 转换 | 转换 | 转换 | 转换 | 转换 | 原生保持 |
| `SUBSTR` 的 `0` / 负位置 | 转换 | 转换 | 转换 | 转换 | 转换 | 原生文本函数 |
| `RAND(seed)` | 拒绝 | 拒绝 | 拒绝 | 保留 | 保留输出 | 拒绝 |
| `REVERSE` | 拒绝 | 原生 | 拒绝 | 原生 | 按目标库函数输出 | `reverseUTF8` |
| `CAST(... AS TIME)` | 支持 | 支持 | 拒绝 | 支持 | 支持 | 支持 |

版本能力：

- SQL Server `DATE_FORMAT` / 带格式 `TO_CHAR` 使用 `FORMAT`，要求 SQL Server 2012+。
- SQL Server `GROUP_CONCAT` 使用 `STRING_AGG`，`CONCAT_WS` 使用原生函数，二者要求 SQL Server 2017+；`ToSQLServer08` 会明确拒绝。
- ClickHouse `STR_TO_DATE` 使用 `parseDateTime`，要求 ClickHouse 23.3+。
- SQLite 建议使用 3.44+；JSON 路径运算符要求 3.38+，`RIGHT JOIN` / `FULL JOIN` 要求 3.39+，带 `ORDER BY` 的聚合要求 3.44+。数学函数要求 SQLite 启用 `SQLITE_ENABLE_MATH_FUNCTIONS`。
- Oracle 12c 方言基线拒绝 `GROUP_CONCAT(DISTINCT ...)`；Oracle 19c 才提供 `LISTAGG DISTINCT`，且仍有限制，因此不在当前无损保证范围内。

## 集合运算

基础集合运算按以下规则处理：

| 运算 | MySQL | SQLite | PostgreSQL | Oracle | SQL Server | 达梦 | ClickHouse |
| --- | --- | --- | --- | --- | --- | --- | --- |
| `UNION` / `UNION ALL` | 支持 | 支持 | 支持 | 支持 | 支持 | 支持 | 支持 |
| `INTERSECT` | 支持 | 支持 | 支持 | 支持 | 支持 | 支持 | 支持 |
| `EXCEPT` | 支持 | 支持 | 支持 | 转换 `MINUS` | 支持 | 转换 `MINUS` | 支持 |
| `INTERSECT ALL` / `EXCEPT ALL` | 按 MySQL 版本 | 拒绝 | 支持 | 拒绝 | 拒绝 | 拒绝 | 按引擎能力 |

MySQL 对 `INTERSECT` / `EXCEPT` 的支持取决于数据库版本，部署前应确认 MySQL 8.0.31+ 或实际目标版本。

## MySQL 兼容分析方言

Doris、StarRocks 都通过 MySQL 协议提供查询能力，并作为兄弟方言分别继承 `ToMySQL`：

```text
ToMySQL
├── ToDoris
└── ToStarRocks
```

| 能力 | Doris | StarRocks |
| --- | --- | --- |
| 核心 SELECT / JOIN / WHERE / GROUP BY / ORDER BY / LIMIT | 支持 | 支持 |
| 非递归 CTE、`ROWS` / `RANGE` 窗口帧 | 支持 | 支持 |
| 集合运算 | 按目标版本 | 按目标版本 |
| 基础 INSERT / UPDATE / DELETE 语法 | 支持，受表模型和 Key 类型约束 | 支持，受表模型和 Key 类型约束 |
| `NATURAL JOIN` / `JOIN ... USING` | 拒绝 | 拒绝 |
| `GROUP_CONCAT` | 支持 `DISTINCT` 和位置分隔符，不支持 `ORDER BY` | 支持 `DISTINCT`、`ORDER BY` 和 `SEPARATOR` |
| `<=>` / `DIV` / `REGEXP` | 支持 | 支持 |
| 查询锁 `FOR UPDATE` / `FOR SHARE` | 拒绝 | 拒绝 |
| `ON DUPLICATE KEY UPDATE` / `REPLACE INTO` / `INSERT IGNORE` | 拒绝 | 拒绝 |
| MySQL INSERT 修饰符、`SET`、行别名 | 拒绝 | 拒绝 |
| UPDATE JOIN / ORDER BY / LIMIT、DELETE ORDER BY / LIMIT | 拒绝 | 拒绝 |
| MySQL SELECT 修饰符、optimizer hint、`STRAIGHT_JOIN` | 拒绝 | 拒绝 |
| 递归 CTE、`WINDOW` 命名窗口、`GROUPS` 帧、`WITH ROLLUP` | 拒绝 | 拒绝 |
| `LATERAL`、`JSON_TABLE` / `JSON_VALUE`、`VALUES ROW` | 拒绝 | 拒绝 |
| `SELECT ... INTO`、`LOAD DATA INFILE`、MySQL `PARTITION` 表选择 | 拒绝 | 拒绝 |
| `XOR`、`BINARY`、`COLLATE`、JSON 路径运算符、`CAST AS JSON`、特殊 MySQL 字面量 | 拒绝 | 拒绝 |
| `CREATE TABLE`、`ALTER TABLE`、`CREATE/DROP INDEX` | 拒绝，需使用分析库原生 DDL | 拒绝，需使用分析库原生 DDL |
| `CREATE/DROP DATABASE`、单表 `DROP TABLE`、`TRUNCATE TABLE` | 支持 | 支持 |

基础 `UPDATE` 和 `DELETE` 的 SQL 结构可以翻译，但是否可执行取决于模型表、Primary Key / Unique Key / Aggregate Key 等表设计。Doris、StarRocks 不应被当作具备完整 OLTP 事务语义的 MySQL 替代品。

建议面向 Doris 2.1+ 与 StarRocks 3.5+ 使用。StarRocks 3.0.6+ 的 `GROUP_CONCAT` 分隔符要求使用 `SEPARATOR sep`，不能沿用早期位置分隔符写法。

## 特殊方言

### TDengine

`ToTdEngine` 在通用查询渲染上增加 TDengine 分区、窗口、`SLIMIT`、`USING ... TAGS(...)` 等输出，但不翻译 MySQL 关系型 DDL。详见 [TDengine 时序库](/expand/tdengine)。

### Apache IoTDB

`ToIoTDB` 只针对 IoTDB 2.0 表模型，不支持树模型、时间窗口函数和 IoTDB 专有语法。普通 `INSERT IGNORE` 与 `REPLACE INTO` 会被拒绝。详见 [IoTDB 表模型](/expand/iotdb)。

## 调试方言边界

1. 打开 [DebugListener](/observe/listener) 查看最终 SQL。
2. 在 [行为测试](/guide/testing) 中使用目标 `ToSQL` 实例直接翻译。
3. 确认错误来自方言边界，而不是 SQL 解析或插件注入。

```java
PackageStatement statement = (PackageStatement) new PackageExpr(
        new ExprReader("SELECT JSON_OBJECT('id', `id`) FROM `account`"),
        null
).expr();

String sql = new ToPostgreSQL().toStr(statement, null, null);
```

## 相关

- [MySQL 风格 SQL 兼容](/reference/sql-compatibility)
- [SQL 函数参考](/reference/sql-functions)
- [支持的数据库](/guide/database)
- [架构与执行链路](/guide/architecture)
