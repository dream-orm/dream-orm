---
description: "dream-orm 1.5.0 MySQL 风格 SQL 兼容范围、解析规则、参数绑定与边界说明。"
---

# MySQL 风格 SQL 兼容

dream-orm 的 SQL 入口统一按 MySQL 风格书写。解析器不会做字符串替换，而是先生成 `Statement` 抽象树，再由 `Inject` 和 `ToSQL` 处理。这样同一段 SQL 才能同时支持插件治理、参数扫描、缓存表集合和多方言渲染。

本页描述当前 1.5.0 的语句级兼容范围。具体方言是否支持某个节点，见 [方言兼容矩阵](/reference/dialect-matrix)。

## 解析流程

```text
MySQL 风格 SQL
  → PackageExpr / 各语法 Expr
  → Statement 抽象树
  → Inject 改写
  → ToSQL 渲染
  → JDBC 参数绑定
```

SQL 中可以混用框架的 `@函数`，例如 `@?()`、`@*()`、`@foreach()`。`@?()` 在渲染时扫描为 JDBC 占位符，参数顺序严格跟随最终 SQL 的占位符顺序。参见 [内置 @函数](/reference/functions)。

## 查询

### 基础 SELECT

支持标准查询结构和 MySQL 常用扩展：

- `SELECT` / `DISTINCT` / `DISTINCTROW`
- 多表 `FROM`、逗号连接、`INNER` / `LEFT` / `RIGHT` / `FULL` / `CROSS JOIN`
- `NATURAL [INNER | LEFT [OUTER] | RIGHT [OUTER] | FULL [OUTER]] JOIN`
- `JOIN ... USING (column [, ...])`
- `ON`、派生表、派生表列别名 `AS t(id, name)`
- `WHERE`、`GROUP BY`、`HAVING`、`ORDER BY`、`LIMIT`、`OFFSET`
- `UNION` / `INTERSECT` / `EXCEPT`，支持 `ALL`
- `FOR UPDATE`、`FOR SHARE`、旧式 `LOCK IN SHARE MODE`

```sql
SELECT DISTINCT `a`.`id`, `a`.`name`
FROM `account` AS `a`
WHERE `a`.`status`=1
ORDER BY `a`.`id` DESC
LIMIT 0,20
```

自然连接与 `USING` 连接：

```sql
SELECT * FROM `account` NATURAL LEFT JOIN `profile`;
SELECT * FROM `account` JOIN `profile` USING (`account_id`, `tenant_id`);
```

解析器会保留 NATURAL 标志和 `USING` 列清单；目标方言是否支持由 [方言兼容矩阵](/reference/dialect-matrix) 决定。

### 查询修饰符与简写

支持以下 MySQL `SELECT` 修饰符：

```sql
SELECT DISTINCTROW HIGH_PRIORITY STRAIGHT_JOIN
       SQL_SMALL_RESULT SQL_NO_CACHE `id`
FROM `account`
```

支持集合：

- `HIGH_PRIORITY`
- `STRAIGHT_JOIN`
- `SQL_SMALL_RESULT`
- `SQL_BIG_RESULT`
- `SQL_BUFFER_RESULT`
- `SQL_NO_CACHE`
- `SQL_CACHE`
- `SQL_CALC_FOUND_ROWS`

`DISTINCTROW` 会规范化为 `DISTINCT`。这些修饰符只在 MySQL 方言中保留，其他方言会明确报错。

支持 `STRAIGHT_JOIN` 表连接符：

```sql
SELECT *
FROM `account` `a`
STRAIGHT_JOIN `profile` `p` ON `p`.`account_id`=`a`.`id`
```

支持 MySQL 8 的 `TABLE` 查询简写：

```sql
TABLE `account` ORDER BY `id` DESC LIMIT 10 OFFSET 5
```

解析器会把它规范化为等价的 `SELECT * FROM` 查询，因此可以继续翻译到其他方言。

### CTE 与集合运算

支持单个或多个 CTE、列清单和递归 CTE：

```sql
WITH RECURSIVE `seq`(`n`) AS (
  SELECT 1
  UNION ALL
  SELECT `n`+1 FROM `seq` WHERE `n`<10
)
SELECT `n` FROM `seq`;
```

支持 `WITH` 后接 `SELECT`、`INSERT`、`UPDATE`、`DELETE` 和 `REPLACE` 语句。递归 CTE 只输出到支持 `WITH RECURSIVE` 的方言；不支持时会报错，不会静默去掉 `RECURSIVE`。

### 窗口函数与命名窗口

支持：

- `OVER`、`PARTITION BY`、`ORDER BY`
- `ROWS` / `RANGE` / `GROUPS` 帧
- `UNBOUNDED PRECEDING`、`CURRENT ROW`、`UNBOUNDED FOLLOWING`
- `BETWEEN ... AND ...`
- 绑定参数作为帧偏移量
- `WINDOW w1 AS (...)` 命名窗口及窗口继承

```sql
SELECT
  `dept_id`,
  SUM(`amount`) OVER `w2` AS `rolling_amount`
FROM `account`
WINDOW `w1` AS (PARTITION BY `dept_id`),
       `w2` AS (`w1` ORDER BY `created_at`
         ROWS BETWEEN 6 PRECEDING AND CURRENT ROW);
```

`GROUPS` 帧目前只在 PostgreSQL 方言中启用；命名窗口由 MySQL、PostgreSQL 和 Oracle 方言支持。

### JSON_TABLE 与派生表

支持 MySQL 8 结构化 `JSON_TABLE`：

```sql
SELECT `jt`.`id`, `jt`.`name`
FROM `account` AS `a`,
JSON_TABLE(
  `a`.`payload`, '$[*]' COLUMNS(
    `id` INT PATH '$.id',
    `name` VARCHAR(64)
      CHARACTER SET utf8mb4
      COLLATE utf8mb4_0900_ai_ci
      PATH '$.name',
    `exists_flag` BOOLEAN EXISTS PATH '$.flag',
    NESTED PATH '$.items[*]' COLUMNS(
      `item` VARCHAR(32) PATH '$.item'
        DEFAULT '\"none\"' ON EMPTY
    )
  )
) AS `jt`;
```

支持列类型参数、`SIGNED` / `UNSIGNED`、`PATH`、`EXISTS PATH`、`CHARACTER SET`、`COLLATE`、`ON EMPTY`、`ON ERROR` 以及嵌套路径。

支持 `LATERAL` 派生表：

```sql
SELECT *
FROM `account` AS `a`,
LATERAL(
  SELECT * FROM `profile` AS `p`
  WHERE `p`.`account_id`=`a`.`id`
  LIMIT 1
) AS `l`;
```

### 分组与全文检索

支持 `GROUP BY ... WITH ROLLUP`：

```sql
SELECT `dept_id`, SUM(`amount`)
FROM `account`
GROUP BY `dept_id` WITH ROLLUP
```

MySQL、PostgreSQL 和 Oracle 方言支持该节点；PostgreSQL / Oracle 会转换为 `ROLLUP(...)`。

支持 MySQL 全文检索：

```sql
SELECT `id`
FROM `article`
WHERE MATCH(`title`,`body`)
      AGAINST(@?(keyword) IN BOOLEAN MODE WITH QUERY EXPANSION);
```

支持自然语言模式、布尔模式、`WITH QUERY EXPANSION` 以及它们的组合。

## 插入、替换与 UPSERT

### INSERT

支持：

- `INSERT [LOW_PRIORITY | DELAYED | HIGH_PRIORITY] [IGNORE] [INTO]`
- `INSERT ... VALUES`、`INSERT ... VALUE`
- `INSERT ... SET`
- `INSERT ... SELECT`
- 表分区 `PARTITION (...)`
- MySQL 8 行别名与列别名
- `VALUES(column)` 引用
- `ON DUPLICATE KEY UPDATE`

```sql
INSERT LOW_PRIORITY INTO `account`(`id`,`name`,`age`)
VALUES(@?(id),@?(name),@?(age)) AS `new`(`id_alias`,`name_alias`,`age_alias`)
ON DUPLICATE KEY UPDATE
  `name`=VALUES(`name`),
  `age`=`new`.`age_alias`;
```

`INSERT ... SET` 后也可以声明行别名：

```sql
INSERT INTO `account`
SET `name`=@?(name), `age`=@?(age) AS `new`
ON DUPLICATE KEY UPDATE `age`=`new`.`age`;
```

### REPLACE

支持 `REPLACE` 的 MySQL 扩展：

```sql
REPLACE LOW_PRIORITY INTO `account` PARTITION (`p0`)
SET `name`=@?(name), `age`=@?(age);
```

支持可选 `INTO`、`LOW_PRIORITY` / `DELAYED`、MySQL hint、`PARTITION`、列清单、`VALUES` / `VALUE`、`SET` 和 `SELECT`。

`ON DUPLICATE KEY UPDATE`、行别名、MySQL 插入修饰符和 `REPLACE` 专属语法不能无损转换到其他方言，非 MySQL 方言会明确报错。

## 更新与删除

### UPDATE

支持：

- `LOW_PRIORITY`、`IGNORE`
- optimizer hint
- 表分区
- 多表 `UPDATE ... JOIN ... SET`
- `ORDER BY`、`LIMIT`

```sql
UPDATE /*+ NO_RANGE_OPTIMIZATION(`account`) */ `account` `a`
JOIN `profile` `p` ON `p`.`account_id`=`a`.`id`
SET `a`.`name`=@?(name), `p`.`bio`=@?(bio)
WHERE `a`.`id`=@?(id)
ORDER BY `a`.`id`
LIMIT 1;
```

### DELETE

支持：

- `LOW_PRIORITY`、`QUICK`、`IGNORE`
- optimizer hint
- 表分区
- `ORDER BY`、`LIMIT`
- `DELETE targets FROM ...`
- `DELETE FROM targets USING ...`

```sql
DELETE `a`, `p`
FROM `account` `a`
JOIN `profile` `p` ON `p`.`account_id`=`a`.`id`
WHERE `a`.`id`=@?(id);
```

## LOAD DATA 与 SELECT INTO

### LOAD DATA

支持 MySQL 批量导入语句的大部分常用选项：

```sql
LOAD DATA LOW_PRIORITY LOCAL
INFILE '/tmp/account.csv'
REPLACE INTO TABLE `account` PARTITION (`p0`,`p1`)
CHARACTER SET utf8mb4
FIELDS TERMINATED BY ','
  OPTIONALLY ENCLOSED BY '"'
  ESCAPED BY '\\'
LINES STARTING BY '>' TERMINATED BY '\n'
IGNORE 1 LINES
(`id`,`name`)
SET `age`=@?(age);
```

支持：

- `LOW_PRIORITY` / `CONCURRENT`
- `LOCAL`
- `REPLACE` / `IGNORE`
- `PARTITION`
- `CHARACTER SET`
- `FIELDS` / `COLUMNS`
- `TERMINATED BY`、`OPTIONALLY ENCLOSED BY`、`ENCLOSED BY`、`ESCAPED BY`
- `LINES STARTING BY`、`LINES TERMINATED BY`
- `IGNORE n LINES/ROWS`
- 导入列清单和 `SET` 赋值

`LOAD DATA` 只在 MySQL 方言中输出。执行链路会把它识别为写入命令并登记目标表，`SET` 中的 `@?()` 会照常参与预编译参数绑定。

### SELECT INTO

支持用户变量、`OUTFILE` 和 `DUMPFILE`，并支持导出格式选项：

```sql
SELECT `id`, `name`
INTO OUTFILE '/tmp/account.tsv'
CHARACTER SET utf8mb4
FIELDS TERMINATED BY '\t'
  OPTIONALLY ENCLOSED BY '"'
  ESCAPED BY '\\'
LINES STARTING BY '' TERMINATED BY '\n'
FROM `account`
WHERE `id`>=@?(minId);
```

`INTO` 可以出现在结果列之后或查询子句之后；规范化输出统一放在结果列之后。

## 表达式与谓词

### 比较与查询谓词

支持：

- `=`、`<>`、`!=`、`<`、`<=`、`>`、`>=`
- `<=>` 空安全等值
- `IS NULL`、`IS NOT NULL`、`IS TRUE`、`IS FALSE`、`IS NOT FALSE`
- `IN` / `NOT IN`、行值比较、子查询
- `ANY` / `SOME` / `ALL` 量词比较
- `BETWEEN` / `NOT BETWEEN`
- `LIKE` / `NOT LIKE`、`LIKE ... ESCAPE`
- `REGEXP` / `RLIKE`、`NOT REGEXP`
- `SOUNDS LIKE`
- `MEMBER OF`

```sql
SELECT `id`
FROM `account`
WHERE (`a`,`b`) IN ((1,2),(3,4))
  AND `id`=ANY(SELECT `account_id` FROM `profile`)
  AND `name` LIKE 'a\_%' ESCAPE '\\'
  AND 2 MEMBER OF('[1,2,3]');
```

### 算符

支持：

- 算术与位运算：`+`、`-`、`*`、`/`、`%`、`DIV`、`MOD`、`<<`、`>>`、`&`、`|`、`^`
- 逻辑运算：`AND`、`OR`、`XOR`、`&&`、`||`、一元 `!`
- JSON 路径运算符：`->`、`->>`
- 类型与排序规则：`BINARY expr`、`expr COLLATE collation`
- `CAST(... AS JSON)`、`CONVERT(expr USING charset)`

### MySQL 字面量与 INTERVAL

支持：

- `X'FF'`、`x'ff'`
- `B'1010'`、`b'1010'`
- `0xFF`、`0XFF`
- `0b1010`、`0B1010`
- `_utf8mb4'中文'`
- `N'国家'`

支持标准单位以及 MySQL 组合单位：

```sql
SELECT DATE_ADD(`created_at`, INTERVAL 1 MICROSECOND),
       DATE_SUB(`created_at`, INTERVAL '1 2' DAY_HOUR)
FROM `account`;
```

组合单位包括 `YEAR_MONTH`、`DAY_HOUR`、`HOUR_MINUTE`、`MINUTE_SECOND`、`DAY_MINUTE`、`DAY_SECOND`、`HOUR_MICROSECOND`、`MINUTE_MICROSECOND`、`SECOND_MICROSECOND` 和 `DAY_MICROSECOND`。

### CASE、NULL 与默认值

支持 `CASE WHEN ... THEN ... ELSE ... END`、`COALESCE`、`IFNULL`、`NULLIF`、`IF`、`ISNULL`，以及赋值/插入位置的 `DEFAULT` 关键字。

## JSON 能力

除普通 JSON 函数外，以下语法有专门的 AST 节点：

- `JSON_EXTRACT` / `JSON_UNQUOTE`
- `JSON_OBJECT` / `JSON_ARRAY` / `JSON_ARRAYAGG`
- `JSON_VALUE(... RETURNING type NULL DEFAULT ERROR ON EMPTY ERROR ON ERROR)`
- `JSON_TABLE(... COLUMNS(... NESTED PATH ...))`
- `->` / `->>` 路径运算符
- `CAST(... AS JSON)`

```sql
SELECT
  JSON_VALUE(`payload`, '$.name'
    RETURNING VARCHAR(64)
    NULL ON EMPTY
    ERROR ON ERROR) AS `name`,
  `payload`->>'$.amount' AS `amount`
FROM `account`;
```

字符串形式的 JSON Path 会完整保留，不会被当作普通字符串片段截断。

## 查询锁

支持：

```sql
SELECT `id` FROM `account` FOR UPDATE;

SELECT `id` FROM `account` FOR UPDATE OF `account` NOWAIT;

SELECT `id` FROM `account` FOR SHARE SKIP LOCKED;
```

`LOCK IN SHARE MODE` 会规范化为 `FOR SHARE`。`FOR SHARE`、`FOR UPDATE OF`、`NOWAIT` 和 `SKIP LOCKED` 是否可用取决于目标方言，不能无损输出时会抛出 `AntlrException`。

## Hint 与注释

支持：

- MySQL optimizer hints：`/*+ MAX_EXECUTION_TIME(1000) */`
- 版本化注释：`/*!40101 SQL_NO_CACHE */`
- 行注释：`-- comment`
- 普通块注释：`/* comment */`

普通块注释在解析时忽略；optimizer hint 和版本化注释保留在抽象树中，并且只允许 MySQL 方言输出。

## 参数扫描规则

`@?()` 按最终 SQL 的渲染顺序登记参数。以下写法会得到 `payload,path,id` 的顺序：

```sql
SELECT JSON_VALUE(@?(payload), @?(path))
FROM (VALUES ROW(@?(id))) AS `t`(`id`)
```

因此渲染器必须先确定子句顺序，再按 SQL 输出顺序处理每个节点。使用 `@*()` 时，查询会先扫描当前 `FROM` / `JOIN` 表，再展开列清单，避免在 `SELECT` 渲染阶段拿不到表元数据。

## 当前边界

以下 MySQL 语句目前还没有专门的顶层 AST：

- `CREATE` / `ALTER` / `DROP` / `TRUNCATE TABLE`
- `EXPLAIN` / `DESCRIBE` / `SHOW`
- `SET`、`USE`、`CALL`、`DO`
- `START TRANSACTION`、`SAVEPOINT`、`LOCK TABLES`

未知函数调用会按 `MyFunctionStatement` 原样保留函数名和参数，例如 `JSON_MERGE_PATCH(...)`。这保证 MySQL 方言可以继续使用数据库函数，但其他方言不会自动推断等价函数；需要跨库时，应优先使用 [SQL 函数参考](/reference/sql-functions) 中已有专门映射的函数。

## 相关

- [方言兼容矩阵](/reference/dialect-matrix)
- [方言与 SQL 翻译](/core/dialect)
- [SQL 函数参考](/reference/sql-functions)
- [组合场景](/guide/scenarios)
- [测试指南](/guide/testing)
