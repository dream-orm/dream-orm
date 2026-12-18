---
description: "dream-orm 专门解析和跨方言转换的 SQL 函数、通用函数透传规则与常用映射。"
---

# SQL 函数参考

dream-orm 对 SQL 函数分成两层处理：

1. **专门函数节点**：常见 MySQL 函数被解析成独立 `FunctionStatement`，可以按目标方言改写。
2. **通用函数节点**：未专门识别的 `name(...)` 会生成 `MyFunctionStatement`，保留函数名和参数。

因此，MySQL 专属函数在 `ToMySQL` 下通常可以直接保留，但跨方言时只有第一类函数拥有稳定映射。

函数名与左括号之间允许存在空格、制表符或换行；解析完成后会统一渲染为规范的 `name(...)`。

## 字符串函数

以下函数有专门的解析与渲染逻辑：

| 分类 | 函数 |
| --- | --- |
| 长度与编码 | `ASCII`、`LENGTH`、`CHAR_LENGTH`、`CHARACTER_LENGTH` |
| 连接与查找 | `CONCAT`、`CONCAT_WS`、`FIND_IN_SET`、`INSTR`、`LOCATE`、`POSITION` |
| 大小写 | `LCASE`、`LOWER`、`UCASE`、`UPPER` |
| 去空白 | `LTRIM`、`RTRIM`、`TRIM` |
| 截取与填充 | `LEFT`、`RIGHT`、`SUBSTR`、`SUBSTRING`、`LPAD`、`RPAD`、`SPACE` |
| 修改与比较 | `REPEAT`、`REVERSE`、`REPLACE`、`STRCMP` |
| 分组聚合 | `GROUP_CONCAT` |

`GROUP_CONCAT` 解析层支持 `DISTINCT`、`ALL`、`ORDER BY` 和 `SEPARATOR`：

```sql
SELECT GROUP_CONCAT(
  DISTINCT `name`
  ORDER BY `id` DESC
  SEPARATOR '|'
)
FROM `account`;
```

`ALL` 是 MySQL 的默认行为，非 MySQL 方言不会输出目标库不支持的 `ALL`。`DISTINCT` 和 `ORDER BY` 能否无损转换取决于聚合函数能力：

| 方言 | `GROUP_CONCAT` 规则 |
| --- | --- |
| Doris | 支持 `GROUP_CONCAT([DISTINCT] expr [, separator])`；不输出 `ORDER BY` |
| StarRocks | 转换为 `GROUP_CONCAT([DISTINCT] expr [ORDER BY ...] [SEPARATOR sep])` |
| SQLite | 转换为 `GROUP_CONCAT(expr, separator ORDER BY ...)`；要求 SQLite 3.44+，`DISTINCT` 不能同时指定自定义分隔符 |
| PostgreSQL | 转为 `STRING_AGG(CAST(expr AS TEXT), separator ORDER BY ...)`；同时使用 `DISTINCT` 和 `ORDER BY` 时拒绝 |
| Oracle 12c+ | 转为 `LISTAGG(...) WITHIN GROUP(...)`；`DISTINCT` 拒绝，未指定排序时使用 `ORDER BY NULL` |
| SQL Server 2017+ | 转为 `STRING_AGG(...)`；`DISTINCT` 拒绝；`ToSQLServer08` 直接拒绝 |
| 达梦 | 转为 `LISTAGG(...)`；`DISTINCT` 拒绝 |
| ClickHouse | 转为 `arrayStringConcat`；不带排序时支持去重，带排序时要求排序方向一致，混合升降序或 `DISTINCT + ORDER BY` 会拒绝 |

常用方言改写：

| MySQL 写法 | SQLite | PostgreSQL | Oracle | SQL Server | 达梦 | ClickHouse |
| --- | --- | --- | --- | --- | --- | --- |
| `CHAR_LENGTH(x)` | `LENGTH(CAST(x AS TEXT))` | `LENGTH(CAST(x AS TEXT))` | `LENGTH(x)` | `LEN(CONVERT(NVARCHAR(MAX),x)+'x')-1` | `LENGTH(x)` | `CHAR_LENGTH(x)` |
| `LCASE(x)` | `LOWER(x)` | `LOWER(x)` | `LOWER(x)` | `LOWER(x)` | `LCASE(x)` | `lowerUTF8(toString(x))` |
| `UCASE(x)` | `UPPER(x)` | `UPPER(x)` | `UPPER(x)` | `UPPER(x)` | `UCASE(x)` | `upperUTF8(toString(x))` |
| `SUBSTR(x,1,2)` | `SUBSTR(CAST(x AS TEXT),1,2)` | `SUBSTR(CAST(x AS TEXT),1,2)` | `SUBSTR(...)` | `SUBSTRING(CONVERT(NVARCHAR(MAX),x),1,2)` | `SUBSTR(...)` | `substringUTF8(toString(x),1,2)` |
| `INSTR(x,'a')` | `INSTR(x,'a')` | `STRPOS(...)` | `INSTR(...)` | `CHARINDEX(...)` | `INSTR(...)` | `positionUTF8(...)` |
| `IFNULL(x,'')` | `IFNULL(...)` | `COALESCE(...)` | `NVL(...)` | `ISNULL(...)` | `IFNULL(...)` | `IFNULL(...)` |
| `GROUP_CONCAT(x)` | `GROUP_CONCAT(...)` | `STRING_AGG(...)` | `LISTAGG(...)` | `STRING_AGG(...)` | `LISTAGG(...)` | `arrayStringConcat(...)` |

字符串语义补充：

- `CONCAT` 在任一参数为 `NULL` 时返回 `NULL`。PostgreSQL、Oracle、SQL Server 和达梦会显式构造保持该语义的表达式；不会直接使用目标库“忽略 NULL”的 `CONCAT`。
- SQLite 的 `CONCAT` 转换为 `||`，`CONCAT_WS`、`LPAD`、`RPAD`、`REPEAT`、`FIND_IN_SET` 和 `LOCATE` 会改写为保持 MySQL `NULL` 与边界语义的原生 SQLite 表达式。
- `POSITION(substr IN source)` 归一化为 `LOCATE` AST 后参与目标方言转换。
- `SUBSTRING(str FROM pos FOR len)` 归一化到 `SUBSTR` 参数 AST；`TRIM(LEADING|TRAILING|BOTH ... FROM ...)` 会按目标方言改写为原生 `TRIM`/`LTRIM`/`RTRIM`，不能表达时明确拒绝。
- `CONCAT_WS` 在分隔符为 `NULL` 时返回 `NULL`，其余 `NULL` 参数会被跳过。SQL Server 的 `CONCAT_WS` 需要 2017+，`ToSQLServer08` 会拒绝该函数。
- `FIND_IN_SET` 在任一参数为 `NULL` 时返回 `NULL`，未找到、空列表或第一参数包含逗号时返回 `0`。
- `LOCATE` / `SUBSTR` 的 `0` 和负位置、`LEFT` / `RIGHT` 的非正长度均按 MySQL 语义处理。
- Oracle 没有通用字符串 `REVERSE` 函数，`ToOracle` 会明确拒绝，而不是输出无法执行的 SQL。

## 数值、聚合与统计函数

| 分类 | 函数 |
| --- | --- |
| 绝对值与符号 | `ABS`、`SIGN` |
| 三角与对数 | `ACOS`、`ASIN`、`SIN`、`ATAN`、`COS`、`COT`、`TAN`、`LN`、`LOG`、`LOG2`、`LOG10` |
| 取整与幂 | `CEIL`、`CEILING`、`FLOOR`、`ROUND`、`TRUNCATE`、`POW`、`POWER`、`SQRT`、`EXP`、`MOD` |
| 常量与随机数 | `PI`、`RAND` |
| 聚合 | `COUNT`、`SUM`、`AVG`、`MAX`、`MIN` |

`TRUNCATE(x, d)` 会保持向零截断，包含小数位为负数、输入为负数的情况。`RAND()` 按目标方言改写；MySQL、SQL Server 和达梦保留 `RAND(seed)` 的目标函数输出，PostgreSQL、Oracle、ClickHouse 无法在表达式中安全设置随机种子，因此会明确拒绝。

聚合函数可以配合窗口子句：

```sql
SELECT
  COUNT(*) OVER(PARTITION BY `dept_id`) AS `dept_count`,
  AVG(`amount`) OVER(
    PARTITION BY `dept_id`
    ORDER BY `created_at`
    RANGE BETWEEN INTERVAL 7 DAY PRECEDING AND CURRENT ROW
  ) AS `week_avg`
FROM `account`;
```

## 日期与时间函数

支持的专门节点包括：

| 分类 | 函数 |
| --- | --- |
| 当前时间 | `CURDATE`、`CURRENT_DATE`、`CURTIME`、`CURRENT_TIME`、`NOW`、`SYSDATE` |
| 日期构造与转换 | `DATE`、`TIMESTAMP`、`STR_TO_DATE`、`DATE_FORMAT`、`FROM_UNIXTIME`、`UNIX_TIMESTAMP` |
| 日期运算 | `DATE_ADD`、`DATE_SUB`、`DATEDIFF`、`EXTRACT` |
| 日期分量 | `YEAR`、`QUARTER`、`MONTH`、`WEEK`、`WEEKDAY`、`WEEKOFYEAR`、`DAY`、`DAYOFMONTH`、`DAYOFWEEK`、`DAYOFYEAR`、`HOUR`、`MINUTE`、`SECOND`、`TIME` |
| 月末 | `LAST_DAY` |

MySQL 组合 `INTERVAL` 可以与 `DATE_ADD` / `DATE_SUB` 一起使用：

```sql
SELECT DATE_ADD(`created_at`, INTERVAL '1 2' DAY_HOUR)
FROM `account`;
```

这些日期函数由主流关系型方言重写，例如 Oracle 使用自身的日期运算和格式化表达式；时序方言只覆盖其支持子集。未列入专门节点的日期函数仍按通用函数透传，跨方言前应先确认目标数据库是否接受原函数名。

日期转换边界：

- `DATE_FORMAT`、`STR_TO_DATE` 和带格式参数的 `FROM_UNIXTIME` 在非 MySQL 方言中要求格式字符串为字面量。动态格式无法在渲染阶段确认目标库语义，会抛出 `AntlrException`。
- SQL Server 通过 `FORMAT` 转换 MySQL 日期格式，仅支持版本 2012+ 且能无损映射的格式；动态格式或未知指令会拒绝。`ToSQLServer08` 不支持 `FORMAT`。
- `WEEKOFYEAR` 按 ISO 8601 周语义转换：PostgreSQL 使用 `IW`，Oracle/达梦使用 `IW`，SQL Server 计算所在周的星期四，ClickHouse 使用 `toISOWeek`。
- ClickHouse 的 `STR_TO_DATE` 使用 `parseDateTime`；该函数要求 ClickHouse 23.3+。
- SQLite 的 `DATE_FORMAT` 使用 `strftime`，支持常用数值日期格式并以字面量格式为限；任意格式解析器 `STR_TO_DATE` 会明确拒绝。
- Doris、StarRocks 直接复用 MySQL 的常用字符串、数值、日期和聚合函数；无法保证跨版本一致的 MySQL 运算符、特殊字面量和 JSON 扩展会在方言阶段拒绝。

## 条件、控制与类型转换

### NULL 与条件函数

支持：

- `COALESCE`
- `IFNULL`
- `ISNULL`
- `NULLIF`
- `IF(condition, true_value, false_value)`
- `CASE WHEN ... THEN ... ELSE ... END`

这些节点会在不同方言中映射到 `COALESCE`、`NVL`、`ISNULL` 或对应的 `CASE` 表达式。

### CAST 与 CONVERT

`CAST` 支持以下目标类型：

```text
SIGNED
UNSIGNED
FLOAT
DOUBLE
CHAR
DATE
TIME
DATETIME
DECIMAL
JSON
```

`CONVERT` 支持相应目标类型以及 `CONVERT(expr USING charset)`：

```sql
SELECT CAST(@?(amount) AS DECIMAL(10,2)),
       CONVERT(@?(payload) USING utf8mb4)
FROM `account`;
```

`CAST(... AS JSON)` 和 `CONVERT(... USING charset)` 目前只在 MySQL 方言中输出。

类型转换补充：

- MySQL 的 `FLOAT` / `DOUBLE` 分别映射为目标库的 32 位和 64 位近似浮点类型，例如 PostgreSQL `REAL` / `DOUBLE PRECISION`、SQL Server `REAL` / `FLOAT`、Oracle `BINARY_FLOAT` / `BINARY_DOUBLE`、ClickHouse `toFloat32` / `toFloat64`。
- SQL Server `CAST(... AS CHAR)` / `CONVERT(... CHAR)` 使用 `NVARCHAR(MAX)`，避免无长度 SQL Server 字符串默认截断到 30 个字符。
- Oracle 没有通用 `TIME` 数据类型，`ToOracle` 会拒绝 `CAST(... AS TIME)` 与 `CONVERT(... TIME)`，避免生成不可执行 SQL。
- Oracle 风格 `TO_CHAR`、`TO_NUMBER`、`TO_DATE`、`TO_TIMESTAMP` 已在 SQL Server 和 ClickHouse 中映射到格式化、解析或类型转换函数；带无法无损解释的数字格式掩码时会拒绝。

## JSON 与全文函数

### JSON

拥有专门 AST 的 JSON 能力：

| 语法 | MySQL | SQLite | PostgreSQL | 其他方言 |
| --- | --- | --- | --- | --- |
| `JSON_OBJECT(...)` | 支持 | `JSON_OBJECT(...)` | `JSON_BUILD_OBJECT(...)` | 拒绝 |
| `JSON_ARRAY(...)` | 支持 | `JSON_ARRAY(...)` | `JSON_BUILD_ARRAY(...)` | 拒绝 |
| `JSON_ARRAYAGG(...)` | 支持 | `JSON_GROUP_ARRAY(...)` | `JSON_AGG(...)` | 拒绝 |
| `JSON_EXTRACT(...)` | 支持 | `JSON_EXTRACT(...)` | 拒绝 | 拒绝 |
| `JSON_UNQUOTE(...)` | 支持 | `JSON_EXTRACT(...,'$')` | 拒绝 | 拒绝 |
| `JSON_VALUE(...)` | 支持 | 拒绝 | 拒绝 | 拒绝 |
| `JSON_TABLE(...)` | 支持 | 拒绝 | 拒绝 | 拒绝 |
| `->` / `->>` | 支持 | 支持（3.38+） | 拒绝 | 拒绝 |

```sql
SELECT
  JSON_OBJECT('id', `id`, 'name', `name`),
  JSON_VALUE(`payload`, '$.status' RETURNING VARCHAR(32))
FROM `account`;
```

`JSON_TABLE` 是表函数而不是普通表达式，完整列定义和 `NESTED PATH` 用法见 [MySQL 风格 SQL 兼容](/reference/sql-compatibility)。

### 全文检索

`MATCH(columns) AGAINST(expr modifier)` 是专门语法节点，只在 MySQL 方言中输出。支持：

- 默认模式
- `IN NATURAL LANGUAGE MODE`
- `IN BOOLEAN MODE`
- `WITH QUERY EXPANSION`
- 布尔模式与 `WITH QUERY EXPANSION` 组合

```sql
SELECT `id`
FROM `article`
WHERE MATCH(`title`,`body`)
      AGAINST(@?(keyword) IN BOOLEAN MODE);
```

## 通用函数透传

解析器遇到未专门识别的 `FUNCTION(...)` 时，会生成通用 `MyFunctionStatement`。例如：

```sql
SELECT
  LAG(`amount`) OVER(ORDER BY `created_at`),
  JSON_MERGE_PATCH(`base_payload`, `patch_payload`)
FROM `account`;
```

在 `ToMySQL` 中，这两个函数会保留原名和参数。其他方言不会自动猜测 MySQL 函数与目标函数之间的语义差异，因此：

- 可以执行的跨库 SQL 应优先使用有专门映射的函数；
- 数据库专属函数应配合 MySQL 方言使用，或通过 `MyFunctionFactory` 实现自己的函数节点；
- 使用 `JdbcMapper` 时可以直接下发目标数据库原生函数。

## 自定义函数工厂

`dream.myFunctionFactory` 可以配置自定义 `MyFunctionFactory` 实现类。默认实现 `DefaultMyFunctionFactory` 会为未知函数创建 `DefaultMyFunctionStatement`。

自定义工厂可以针对特定函数名返回自己的 `MyFunctionStatement` 子类，从而控制参数解析、方言渲染和克隆行为。修改函数渲染时仍应遵守抽象树规则，不要把外部输入直接拼接成 SQL。

## 排查建议

1. 用 `DebugListener` 确认实际输出的函数名和参数。
2. 检查该函数是否拥有专门的 `FunctionStatement`。
3. 如果是通用函数，确认目标数据库是否原生支持该函数名和参数顺序。
4. 需要跨库时，为该函数增加专门的方言渲染和契约测试。

## 相关

- [MySQL 风格 SQL 兼容](/reference/sql-compatibility)
- [方言兼容矩阵](/reference/dialect-matrix)
- [内置 @函数](/reference/functions)
- [方言与 SQL 翻译](/core/dialect)
