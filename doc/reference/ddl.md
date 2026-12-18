---
description: "dream-orm 1.5.0 DDL 支持：MySQL 风格建表、改表、索引、删表、截断、方言翻译、Session/Mapper 执行、缓存治理与能力边界。"
---

# DDL 语句

dream-orm 1.5.0 重新支持 MySQL 风格 DDL。

DDL 不会作为原始字符串直接透传，而是经过与查询、写入相同的链路：

```text
MySQL 风格 DDL
  → DdlExpr
  → DdlStatement 抽象树
  → 方言能力校验与类型翻译
  → ToSQL 渲染
  → Command 扫描
  → JDBC 执行与缓存清理
```

这样处理有三个直接收益：

- 标识符会按目标方言重新引用，例如 MySQL 反引号转换为 PostgreSQL、Oracle、SQL Server 的双引号。
- 类型、自增、外键动作和 `ALTER TABLE` 语法会按目标数据库转换。
- 无法无损表达的语法会在渲染阶段抛出 `AntlrException`，不会静默输出目标库无法执行的 SQL。

## 执行 DDL

### Session

DDL 直接复用 `Session.execute`：

```java
Session session = drive.session();

session.execute(
        "CREATE TABLE `account`("
                + "`id` BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,"
                + "`name` VARCHAR(64) NOT NULL,"
                + "`email` VARCHAR(128) NULL,"
                + "UNIQUE KEY `uk_account_email` (`email`)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4",
        null
);

session.execute(
        "ALTER TABLE `account` ADD COLUMN `age` INT NULL",
        null
);
```

DDL 的 `execute` 返回值是 JDBC 驱动报告的 `executeUpdate` 结果，不同数据库和语句可能返回 `0`、`1` 或其它合法值（例如 MySQL `CREATE TABLE ... AS SELECT` 可能返回复制行数），不要依赖固定结果判断 DDL 是否成功。

### @Mapper

DDL 也可以声明在 Mapper 接口中：

```java
@Mapper
public interface AccountSchemaMapper {
    @Sql("CREATE TABLE `account`("
            + "`id` BIGINT AUTO_INCREMENT PRIMARY KEY,"
            + "`name` VARCHAR(64) NOT NULL)")
    int createAccountTable();

    @Sql("ALTER TABLE `account` ADD COLUMN `age` INT")
    int addAgeColumn();

    @Sql("CREATE INDEX `idx_account_name` ON `account`(`name`)")
    int createNameIndex();

    @Sql("DROP INDEX `idx_account_name` ON `account`")
    int dropNameIndex();
}
```

Mapper 方法返回值使用 `int`。SQL 仍采用 MySQL 风格，最终由当前 `ToSQL` 方言渲染。

### 命令与缓存

执行链路会把 DDL 转换为明确的命令类型：

| DDL | Command |
| --- | --- |
| `CREATE TABLE` / `CREATE VIEW` / `CREATE DATABASE` / `CREATE INDEX` | `CREATE` |
| `ALTER TABLE` / `ALTER VIEW` / `ALTER DATABASE` | `ALTER` |
| `RENAME TABLE` | `RENAME` |
| `DROP TABLE` / `DROP VIEW` / `DROP DATABASE` / `DROP INDEX` | `DROP` |
| `TRUNCATE TABLE` | `TRUNCATE` |

`CREATE TABLE`、`CREATE/ALTER VIEW`、`ALTER TABLE`、`RENAME TABLE`、`CREATE/DROP INDEX`、`TRUNCATE TABLE` 和 `DROP TABLE` 会登记受影响表。启用全局缓存或版本缓存时，DDL 执行后会清除关联查询缓存；多表 `DROP TABLE`、`DROP VIEW` 和 `RENAME TABLE` 会登记全部表名。

DDL 仍经过监听器、执行器和事务包装，但必须注意数据库自身限制：例如 MySQL 的多数 DDL 会触发隐式提交，应用层事务无法保证 DDL 可回滚。需要原子发布表结构时，应由数据库迁移工具管理。

## CREATE TABLE

支持：

```sql
CREATE [TEMPORARY] TABLE [IF NOT EXISTS] `table` (
  `id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',
  `name` VARCHAR(64) NOT NULL DEFAULT 'unknown',
  `status` TINYINT NOT NULL DEFAULT 1,
  `payload` JSON NULL,
  `created_at` DATETIME(3) NOT NULL DEFAULT CURRENT_TIMESTAMP(3),
  `updated_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,
  PRIMARY KEY (`id`),
  UNIQUE KEY `uk_name` (`name`),
  KEY `idx_status` (`status`),
  FULLTEXT KEY `ft_name` (`name`),
  CONSTRAINT `fk_owner` FOREIGN KEY (`owner_id`) REFERENCES `user`(`id`)
    ON DELETE CASCADE ON UPDATE RESTRICT,
  CONSTRAINT `chk_status` CHECK (`status` >= 0)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COLLATE=utf8mb4_0900_ai_ci
  COMMENT='账号表' ROW_FORMAT=DYNAMIC;
```

### 复制表结构与 CTAS

支持 `CREATE TABLE ... LIKE`：

```sql
CREATE TABLE `account_archive` LIKE `account`;
CREATE TABLE `account_archive` (LIKE `account`);
```

- MySQL/Native 保持 `LIKE`。
- PostgreSQL 转换为 `CREATE TABLE ... (LIKE ... INCLUDING ALL)`，复制列、约束、索引、主键、IDENTITY 和生成列定义，不复制数据。
- Oracle、SQL Server、SQLite 和达梦不能保证同样的结构复制语义，会明确拒绝。

支持 `CREATE TABLE ... AS SELECT`：

```sql
CREATE TABLE `active_account` AS
SELECT `id`, `name`
FROM `account`
WHERE `status`=1;
```

CTAS 会复用完整查询 AST，因此 `SELECT` 中的函数、标识符、分页和连接也会按目标方言翻译。MySQL、PostgreSQL、Oracle、SQLite 和达梦可直接输出 CTAS；SQL Server 当前拒绝，避免生成缺少列类型的临时 `SELECT INTO`。

支持在 `AS SELECT` 前给出显式列定义：

```sql
CREATE TABLE `account_copy` (
  `id` BIGINT NOT NULL,
  `name` VARCHAR(64)
) AS SELECT `id`,`name` FROM `account`;
```

MySQL/Native 保留该列定义；其他方言不能保证与目标数据库 CTAS 语义一致，会明确拒绝。MySQL 不接受只有列名、没有类型定义的 `CREATE TABLE t (id,name) AS SELECT`。

### 表分区

`CREATE TABLE` 支持 MySQL 常用分区定义：

```sql
CREATE TABLE `orders`(
  `id` BIGINT,
  `created_at` DATE
)
PARTITION BY RANGE (YEAR(`created_at`)) (
  PARTITION `p2024` VALUES LESS THAN (2025),
  PARTITION `pmax` VALUES LESS THAN MAXVALUE
);
```

支持：

- `PARTITION BY RANGE` / `RANGE COLUMNS`
- `PARTITION BY LIST` / `LIST COLUMNS`
- `PARTITION BY HASH` / `LINEAR HASH`
- `PARTITION BY KEY` / `LINEAR KEY`
- `PARTITIONS n`
- `VALUES LESS THAN`、`VALUES LESS THAN MAXVALUE`、`VALUES IN`

分区表达式和值复用 SQL AST，会按 MySQL 方言引用标识符。其他关系数据库的分区模型和语法与 MySQL 不等价，因此只有 MySQL/Native 方言接收分区定义，其他方言明确拒绝。

支持分区维护语句：

```sql
ALTER TABLE `orders`
  ADD PARTITION (
    PARTITION `p2026` VALUES LESS THAN (2027),
    PARTITION `pmax` VALUES LESS THAN MAXVALUE
  );
ALTER TABLE `orders` DROP PARTITION `p2024`,`p2025`;
ALTER TABLE `orders` REORGANIZE PARTITION `p2024`,`p2025`
  INTO (PARTITION `p2024_2025` VALUES LESS THAN (2026));
ALTER TABLE `orders` TRUNCATE PARTITION `p2024`;
```

当前仍不支持 `SUBPARTITION`、分区表选项和分区交换语句。

### 列定义

支持常见 MySQL 类型及参数：

- 整数：`TINYINT`、`SMALLINT`、`MEDIUMINT`、`INT` / `INTEGER`、`BIGINT`、`YEAR`
- 精确数值：`DECIMAL`、`DEC`、`NUMERIC`
- 浮点：`FLOAT`、`DOUBLE`、`DOUBLE PRECISION`
- 字符串：`CHAR`、`VARCHAR`、`TEXT`、`TINYTEXT`、`MEDIUMTEXT`、`LONGTEXT`
- 二进制：`BINARY`、`VARBINARY`、`BLOB`、`TINYBLOB`、`MEDIUMBLOB`、`LONGBLOB`
- 日期时间：`DATE`、`TIME`、`DATETIME`、`TIMESTAMP`
- 其他：`BOOLEAN` / `BOOL`、`BIT`、`JSON`、`ENUM`、`SET`

类型参数会保留并按方言决定是否输出，例如 `DECIMAL(10,2)` 会转换为 Oracle `NUMBER(10,2)`，而 PostgreSQL 会丢弃没有实际意义的 `INT(11)` 显示宽度，输出 `INTEGER`。

### 列修饰

支持：

- `NULL` / `NOT NULL`
- `DEFAULT expr`
- `AUTO_INCREMENT`
- `[PRIMARY] KEY`
- `UNIQUE [KEY]`
- `COMMENT '...'`
- `CHARACTER SET charset`、`COLLATE collation`
- `ON UPDATE CURRENT_TIMESTAMP[(fsp)]`
- `UNSIGNED`、`ZEROFILL`
- `BINARY`
- `CHECK (expr) [NOT] ENFORCED`
- `REFERENCES table(columns) [ON DELETE ...]`
- `GENERATED ALWAYS AS (expr) [VIRTUAL | STORED]`

`DEFAULT`、`CHECK`、`ON UPDATE`、生成列表达式和列级 `REFERENCES` 现在都会解析为 AST，其中的函数与标识符会继续参与方言翻译；`AFTER column` 列位置也使用 AST 标识符。

MySQL 专属修饰 `UNSIGNED`、`ZEROFILL`、`COMMENT`、`CHARACTER SET`、`COLLATE`、`ON UPDATE` 和 `BINARY` 不能无损映射到其他关系方言，非 MySQL 方言会明确拒绝。

生成列按目标方言输出：

- MySQL：`GENERATED ALWAYS AS (...) [VIRTUAL | STORED]`。
- PostgreSQL 12+：仅支持 `STORED`，输出 `GENERATED ALWAYS AS (...) STORED`；未声明或 `VIRTUAL` 会拒绝。
- Oracle 12c+：输出 `GENERATED ALWAYS AS (...)`，拒绝 `STORED`。
- SQL Server：转换为 `AS (...)`，`STORED` 转换为 `PERSISTED`。
- SQLite 3.31+：保留 `VIRTUAL` / `STORED`。
- 达梦：当前拒绝生成列。

### 表级约束

支持：

- `PRIMARY KEY (...)`
- `UNIQUE [KEY | INDEX] [name] (...)`
- `KEY | INDEX [name] (...)`
- `FULLTEXT | SPATIAL KEY | INDEX [name] (...)`
- `FOREIGN KEY [name] (...) REFERENCES table (...) [ON DELETE action] [ON UPDATE action]`
- `CHECK (expr) [NOT] ENFORCED`
- 上述约束前的 `CONSTRAINT name`

列/表的 `CHECK ... [NOT] ENFORCED` 状态只在 MySQL 方言保留；其他方言显式设置时拒绝，未设置时正常输出 CHECK。

外键动作支持 `CASCADE`、`RESTRICT`、`SET NULL`、`SET DEFAULT`、`NO ACTION`。方言会按目标语法改写或拒绝：

- SQL Server 将 `RESTRICT` 转换为 `NO ACTION`。
- Oracle、达梦不支持外键 `ON UPDATE`，会明确报错。
- Oracle、达梦下语义默认的 `RESTRICT` / `NO ACTION` 会省略 `ON DELETE` 子句。

列级与表级外键都会转换引用表、引用列和外键动作；需要显式约束名或多个引用列时，推荐使用表级 `CONSTRAINT ... FOREIGN KEY`。

### 表选项

支持：

- `ENGINE=...`
- `[DEFAULT] CHARSET=...` / `[DEFAULT] CHARACTER SET ...`
- `COLLATE=...`
- `COMMENT='...'`
- `AUTO_INCREMENT=...`
- `ROW_FORMAT=...`
- `ENCRYPTION='Y'|'N'`
- `USING ...`

表选项只在 MySQL 方言保留。其他关系方言不会猜测 `InnoDB`、`utf8mb4` 或 MySQL 行格式的等价配置，而是在渲染阶段拒绝。

## ALTER TABLE

支持一次声明一个或多个 MySQL `ALTER TABLE` 动作：

```sql
ALTER TABLE `account`
  ADD COLUMN `email` VARCHAR(128) NULL AFTER `name`,
  DROP COLUMN `age`,
  MODIFY COLUMN `name` VARCHAR(100) NOT NULL,
  CHANGE COLUMN `code` `account_code` VARCHAR(32),
  RENAME COLUMN `old_name` TO `new_name`,
  ADD CONSTRAINT `uk_code` UNIQUE (`account_code`),
  ADD CONSTRAINT `chk_age` CHECK (`age` >= 0),
  DROP INDEX `idx_old`,
  RENAME INDEX `idx_name` TO `idx_account_name`,
  ALTER COLUMN `name` SET DEFAULT 'unknown',
  ALTER COLUMN `age` DROP DEFAULT,
  DROP PRIMARY KEY,
  DROP FOREIGN KEY `fk_owner`,
  RENAME TO `account_v2`;
```

支持的动作：

| 动作 | 语法 |
| --- | --- |
| 新增列 | `ADD [COLUMN] col_definition [FIRST | AFTER col]` |
| 删除列 | `DROP [COLUMN] col` |
| 修改列 | `MODIFY [COLUMN] col_definition [FIRST | AFTER col]` |
| 重命名并修改列 | `CHANGE [COLUMN] old_col new_col col_definition [FIRST | AFTER col]` |
| 重命名列 | `RENAME COLUMN old_col TO new_col` |
| 重命名表 | `RENAME [TO | AS] new_table` |
| 新增约束 | `ADD [CONSTRAINT name] PRIMARY KEY / UNIQUE / FOREIGN KEY / CHECK` |
| 删除约束 | `DROP CONSTRAINT name` |
| 删除索引 | `DROP INDEX | KEY name` |
| 重命名索引 | `RENAME INDEX old_index TO new_index` |
| 设置默认值 | `ALTER [COLUMN] col SET DEFAULT expr` |
| 删除默认值 | `ALTER [COLUMN] col DROP DEFAULT` |
| 删除主键 | `DROP PRIMARY KEY` |
| 删除外键 | `DROP FOREIGN KEY name` |
| 修改索引可见性 | `ALTER INDEX name VISIBLE` / `INVISIBLE` |
| 转换表字符集 | `CONVERT TO CHARACTER SET charset [COLLATE collation]` |
| 分区维护 | `ADD/DROP/REORGANIZE/TRUNCATE PARTITION` |

支持 MySQL 执行策略选项：

```sql
ALTER TABLE `account`
  MODIFY COLUMN `name` VARCHAR(100) NOT NULL,
  ALGORITHM=INPLACE,
  LOCK=NONE;
```

`ALGORITHM` 支持 `DEFAULT`、`COPY`、`INPLACE`、`INSTANT`；`LOCK` 支持 `DEFAULT`、`NONE`、`SHARED`、`EXCLUSIVE`。它们只影响 MySQL 的执行策略，不改变最终表结构，因此 MySQL/Native 保留输出，其他关系方言安全省略。

同时支持 MySQL 表维护动作：

```sql
ALTER TABLE `account`
  ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账号表',
  ALTER INDEX `idx_name` INVISIBLE,
  CONVERT TO CHARACTER SET utf8mb4 COLLATE utf8mb4_bin;
```

- 表选项支持 `ENGINE`、`[DEFAULT] CHARSET`、`[DEFAULT] CHARACTER SET`、`COLLATE`、`COMMENT`、`AUTO_INCREMENT`、`ROW_FORMAT`、`ENCRYPTION`。
- `ALTER INDEX` / `ALTER KEY` 支持设置索引 `VISIBLE` 或 `INVISIBLE`。
- `CONVERT TO CHARACTER SET ... [COLLATE ...]` 保存目标字符集和排序规则。
- 这些是 MySQL 专属能力；PostgreSQL、Oracle、SQL Server、SQLite 等方言会明确拒绝，不会静默丢弃。

方言差异：

- MySQL：完整保留逗号分隔的多动作和 `FIRST` / `AFTER`。
- PostgreSQL：`MODIFY COLUMN` 拆分为 `ALTER COLUMN ... TYPE`、`SET/DROP NOT NULL`、`SET/DROP DEFAULT`；支持重命名列/表、`ALTER COLUMN SET/DROP DEFAULT` 和 `DROP CONSTRAINT`。PostgreSQL 不允许把 `RENAME COLUMN` 与其它列动作放在同一条 `ALTER TABLE` 中，因此 `CHANGE COLUMN` 明确拒绝；可按 `RENAME COLUMN` + `MODIFY COLUMN` 分两步执行。
- Oracle：`ADD COLUMN` 输出为 `ADD`，`MODIFY COLUMN` 输出为 `MODIFY (...)`，`RENAME INDEX` 输出为 `ALTER INDEX ... RENAME TO`；拒绝 `CHANGE COLUMN`、列位置和 `DROP INDEX` 动作。
- SQL Server：`MODIFY COLUMN` 转为 `ALTER COLUMN`，只允许 `NULL` / `NOT NULL` 修饰；列、表、索引重命名转换为 `EXEC sp_rename`，要求单个重命名动作。
- SQLite：只接受单个 `ADD` / `DROP` / `RENAME COLUMN` / `RENAME TABLE` 动作，拒绝 `ALTER TABLE ADD CONSTRAINT` 等 SQLite 不支持的语法。
- 达梦：支持单动作 `MODIFY`、重命名、`RENAME INDEX` 和 `DROP CONSTRAINT`，拒绝多动作与列位置。

## 视图 DDL

支持：

```sql
CREATE OR REPLACE VIEW `account_view`(`id`,`name`) AS
SELECT `id`,`name` FROM `account` WHERE `enabled`=1
WITH LOCAL CHECK OPTION;

ALTER VIEW `account_view` AS
SELECT `id`,`name`,`updated_at` FROM `account`
WITH CHECK OPTION;

DROP VIEW IF EXISTS `account_view`, `account_legacy` CASCADE;
```

MySQL 视图定义前后置属性会保存在 AST 中：

```sql
CREATE ALGORITHM=MERGE
       DEFINER='root'@'%'
       SQL SECURITY INVOKER
VIEW `account_view` AS
SELECT `id`,`name` FROM `account`;

ALTER ALGORITHM=TEMPTABLE
      SQL SECURITY DEFINER
VIEW `account_view` AS
SELECT * FROM `account`;
```

`ALGORITHM` 支持 `UNDEFINED`、`MERGE`、`TEMPTABLE`，`SQL SECURITY` 支持 `DEFINER`、`INVOKER`。这些属性只在 MySQL/Native 保留，其他方言明确拒绝。

视图列清单、`AS` 后的查询和 `WITH [CASCADED|LOCAL] CHECK OPTION` 都保留在 AST 中，查询部分继续使用完整方言翻译。

方言行为：

- MySQL/Native：保留 `CREATE [OR REPLACE] VIEW`、`ALTER VIEW`、列清单和 `LOCAL` / `CASCADED` CHECK OPTION。
- PostgreSQL：支持创建、替换、列清单和多视图删除；`ALTER VIEW` 转换为 `CREATE OR REPLACE VIEW`，删除支持 `IF EXISTS` 和 `CASCADE` / `RESTRICT`。
- Oracle / 达梦：支持 `CREATE OR REPLACE VIEW`、列清单和 `WITH CHECK OPTION`；`ALTER VIEW` 转换为 `CREATE OR REPLACE VIEW`，拒绝 MySQL `LOCAL` 语义、`IF EXISTS` 和多视图删除。
- SQL Server：`CREATE OR REPLACE VIEW` 转换为 `CREATE OR ALTER VIEW`（SQL Server 2016 SP1+）；`ALTER VIEW` 保留，支持多视图删除和 `DROP VIEW IF EXISTS`。`ToSQLServer08` 拒绝 `OR REPLACE`。
- SQLite：支持普通 `CREATE VIEW` 和 `DROP VIEW IF EXISTS`；不支持 `ALTER VIEW`、`OR REPLACE` 和 `WITH CHECK OPTION`。
- ClickHouse、Doris、StarRocks、IoTDB、TDengine：当前拒绝这套关系型视图 DDL。

缓存按 SQL 中出现的表名清理，当前不会读取数据库视图依赖图。若对数据库视图查询启用全局缓存，而底层表由其他入口修改，可能无法按底层表名自动失效，应改用会话缓存或关闭该视图查询的全局缓存。

## RENAME TABLE

支持 MySQL 多表重命名：

```sql
RENAME TABLE
  `account` TO `account_v2`,
  `profile` TO `profile_v2`;
```

方言转换：

- MySQL / Native：保留 `RENAME TABLE` 和多表列表。
- PostgreSQL、Oracle、SQLite、达梦：单组重命名转换为 `ALTER TABLE old RENAME TO new`；多组场景无法保证为同一条原子语句，会拒绝。
- SQL Server：转换为 `EXEC sp_rename 'schema.old','new'`。
- `ALTER TABLE old RENAME TO new` 与单表 `RENAME TABLE` 使用相同的目标方言逻辑。
- 非 MySQL 方言不支持在一条重命名语句中同时把表移动到另一个模式，带模式的新表名会拒绝。

## DROP TABLE 与 TRUNCATE

支持：

```sql
DROP TABLE `account`;
DROP TABLE IF EXISTS `account`, `account_detail` CASCADE;
DROP TEMPORARY TABLE `tmp_account`;
TRUNCATE TABLE `account`;
```

MySQL 支持多表删除、`CASCADE` / `RESTRICT` 和临时表写法。PostgreSQL 支持多表删除和 `CASCADE` / `RESTRICT`，但不支持 `DROP TEMPORARY TABLE` 关键字。Oracle、SQL Server、SQLite、达梦、ClickHouse 等方言不支持多表 `DROP TABLE`，会明确拒绝。

SQLite 没有 `TRUNCATE TABLE`，且不能无损保持自增序列重置语义，因此该操作会被拒绝，请使用 `DELETE FROM`。

## 索引 DDL

支持：

```sql
CREATE INDEX `idx_name` ON `account`(`name`);
CREATE UNIQUE INDEX `uk_code` USING BTREE ON `account`(`code` DESC);
CREATE FULLTEXT INDEX `ft_body` ON `article`(`body`);
CREATE SPATIAL INDEX `sp_location` ON `store`(`location`);
CREATE INDEX `idx_lower_name` ON `account`((LOWER(`name`)))
  COMMENT '名称小写索引' VISIBLE;
DROP INDEX `idx_name` ON `account`;
```

解析器同时接受 `USING BTREE` 位于 `ON` 之前或列清单之后，规范化输出统一放在索引名之后。

支持索引表达式和选项：

- 函数/表达式索引：`((LOWER(name)))`
- `COMMENT '...'`
- `VISIBLE` / `INVISIBLE`
- `KEY_BLOCK_SIZE [=] n`
- `WITH PARSER parser_name`
- `ENGINE_ATTRIBUTE` / `SECONDARY_ENGINE_ATTRIBUTE`
- `USING BTREE` / `HASH`

这些选项可用于 `CREATE INDEX`、`ALTER TABLE ADD INDEX` 和建表内嵌的 `PRIMARY KEY` / `UNIQUE` / `KEY` 定义。

方言行为：

- MySQL：支持 `UNIQUE`、`FULLTEXT`、`SPATIAL`、前缀长度、`ASC` / `DESC` 和 `USING`；MySQL 8.0 本身不支持索引 DDL 的 `IF [NOT] EXISTS`，该写法会明确拒绝。
- PostgreSQL：支持 `CREATE INDEX IF NOT EXISTS` 和 `DROP INDEX IF EXISTS`，支持列排序方向；输出 `DROP INDEX name`，移除 MySQL 的 `ON table`。
- Oracle：支持普通索引和 `ASC` / `DESC`，不支持 `IF [NOT] EXISTS`。
- SQL Server：输出 `DROP INDEX name ON table`；`ToSQLServer` 支持 `DROP INDEX IF EXISTS`（SQL Server 2016+），不支持 `CREATE INDEX IF NOT EXISTS`。
- SQLite：支持 `IF [NOT] EXISTS` 和列排序方向，但输出 `DROP INDEX name` 时不带 `ON table`。
- 索引前缀长度、内嵌 `KEY`、`FULLTEXT` 和 `SPATIAL` 属于 MySQL 能力，非 MySQL 方言会拒绝。
- 函数索引表达式在 MySQL、PostgreSQL、Oracle 和 SQLite 输出；SQL Server、达梦会拒绝。索引选项只在 MySQL/Native 输出。

索引重命名使用 MySQL 风格输入：

```sql
ALTER TABLE `account` RENAME INDEX `idx_old` TO `idx_new`;
```

- MySQL：输出 `ALTER TABLE ... RENAME INDEX`。
- PostgreSQL、Oracle、达梦：输出独立的 `ALTER INDEX ... RENAME TO ...`，不能与其它 `ALTER TABLE` 动作混合。
- SQL Server：输出 `EXEC sp_rename 'schema.table.idx_old','idx_new','INDEX'`。
- SQLite：没有重命名索引语句，明确拒绝。

## 数据库 DDL

支持：

```sql
CREATE DATABASE IF NOT EXISTS `demo` DEFAULT CHARACTER SET utf8mb4;
ALTER DATABASE `demo` CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci;
DROP DATABASE IF EXISTS `demo`;
```

`SCHEMA` 会规范化为 `DATABASE`。支持范围：

| 方言 | CREATE / DROP DATABASE | IF NOT EXISTS / IF EXISTS |
| --- | --- | --- |
| MySQL | 支持 | 支持 |
| PostgreSQL | 支持 | 仅 DROP 支持 `IF EXISTS`；`CREATE DATABASE` 不支持 `IF NOT EXISTS` |
| Oracle / 达梦 | 拒绝，使用用户或模式管理 | 拒绝 |
| SQL Server | 支持 | 仅 DROP 支持 `IF EXISTS`；2008 方言拒绝 |
| SQLite | 拒绝，使用 `ATTACH DATABASE` | 拒绝 |
| ClickHouse | 支持 | 支持 |
| Doris / StarRocks | 支持 | 支持 |
| IoTDB / TDengine | 拒绝 MySQL 关系型 DDL | 拒绝 |

`ALTER DATABASE` 支持字符集、排序规则和 `ENCRYPTION` 等 MySQL 数据库选项，并允许省略数据库名以修改当前数据库。该语法是 MySQL 专属能力，其他方言会明确拒绝。

## 方言能力矩阵

| 方言 | CREATE TABLE | ALTER TABLE | 索引 DDL | DROP TABLE | TRUNCATE |
| --- | --- | --- | --- | --- | --- |
| MySQL / Native | 支持 | 支持 | 支持 | 支持 | 支持 |
| PostgreSQL | 转换 | 转换/部分拒绝 | 转换 | 支持 | 支持 |
| Oracle 12c+ | 转换 | 转换/部分拒绝 | 转换 | 支持 | 支持 |
| Oracle 11g | 转换，但拒绝 `AUTO_INCREMENT` | 同 Oracle | 转换 | 支持 | 支持 |
| SQL Server 2016+ | 转换 | 单动作转换 | 转换 | 支持 `IF EXISTS` | 支持 |
| SQL Server 2008 | 转换 | 单动作转换 | 转换 | 不支持 `IF EXISTS` | 支持 |
| SQLite | 转换 | 单动作、部分支持 | 转换 | 支持单表 | 拒绝 |
| 达梦 | 转换 | 单动作转换 | 转换 | 支持单表 | 支持 |
| ClickHouse | 拒绝 | 拒绝 | 拒绝 | 支持单表 | 支持 |
| Doris / StarRocks | 拒绝 | 拒绝 | 拒绝 | 支持单表 | 支持 |
| IoTDB / TDengine | 拒绝 | 拒绝 | 拒绝 | 拒绝 | 拒绝 |

### MySQL

MySQL 方言与 Native 方言完整保留解析出的 MySQL DDL，包括表选项、分区、视图、函数索引、索引选项、`CHECK ENFORCED`、全文/空间索引、生成列、列位置、`ALGORITHM/LOCK` 和自增语法。

### PostgreSQL

以 PostgreSQL 10+ 为基线：

- `AUTO_INCREMENT` 转换为 `GENERATED BY DEFAULT AS IDENTITY`。
- `DATETIME` 转换为 `TIMESTAMP`。
- `TINYINT` 转换为 `SMALLINT`，`MEDIUMINT` 转换为 `INTEGER`。
- `BINARY`、`VARBINARY`、`BLOB` 系列转换为 `BYTEA`。
- `TINYTEXT`、`MEDIUMTEXT`、`LONGTEXT` 转换为 `TEXT`。
- 支持 `CREATE TABLE IF NOT EXISTS`、`CREATE TABLE ... LIKE ... INCLUDING ALL`、CTAS、多表 `DROP TABLE`、`CASCADE` / `RESTRICT`、列/表/索引重命名和 `DROP CONSTRAINT`。
- 支持 `CREATE OR REPLACE VIEW`、多视图删除和函数索引；`ALTER VIEW` 转换为 `CREATE OR REPLACE VIEW`。
- `MODIFY COLUMN` 会拆分转换为 PostgreSQL 的 `ALTER COLUMN` 动作；`CHANGE COLUMN` 因 PostgreSQL 不允许重命名列和其它列动作共处一条语句而拒绝。
- 生成列要求显式 `STORED`，基线为 PostgreSQL 12+。
- 支持 `ALTER COLUMN ... SET/DROP DEFAULT` 和 `DROP INDEX IF EXISTS`。
- 拒绝 `DROP PRIMARY KEY`、索引前缀、列位置、表选项和 MySQL 专属列修饰。

### Oracle

以 Oracle 12c 为基线：

- 字符串转换为 `VARCHAR2` / `NVARCHAR2`。
- 整数转换为 `NUMBER(3/5/8/10/19)`。
- `DECIMAL` / `NUMERIC` 转换为 `NUMBER`。
- `TEXT` 系列转换为 `CLOB`，二进制大对象转换为 `BLOB`，`BINARY` / `VARBINARY` 转换为 `RAW`。
- `BOOLEAN` 转换为 `NUMBER(1)`。
- `DATETIME` 转换为 `TIMESTAMP`。
- `AUTO_INCREMENT` 转换为 `GENERATED BY DEFAULT ON NULL AS IDENTITY`。
- `MODIFY COLUMN` 转换为 `MODIFY (column_definition)`。
- `RENAME INDEX` 转换为 `ALTER INDEX ... RENAME TO`。
- 支持普通视图和 `CREATE OR REPLACE VIEW`，`ALTER VIEW` 转换为 `CREATE OR REPLACE VIEW`；`LOCAL CHECK OPTION` 拒绝。
- 生成列转换为 `GENERATED ALWAYS AS (...)`，只支持 Oracle 的虚拟列语义；`STORED` 会拒绝。
- 支持 CTAS；`CREATE TABLE ... LIKE` 因无法保留完整约束和索引定义而拒绝。
- `DROP FOREIGN KEY name` 转换为 `DROP CONSTRAINT name`。
- `ToOracle11` 会拒绝 `AUTO_INCREMENT`，因为 Oracle 11g 没有原生 IDENTITY 列。
- 不支持 `IF [NOT] EXISTS`、多表删表、`CASCADE`、`DROP INDEX ... ON table`、列位置和表选项。

### SQL Server

以 SQL Server 2016+ 为基线，`ToSQLServer08` 关闭 2016 才支持的 `DROP ... IF EXISTS`：

- `VARCHAR` / `CHAR` 转换为 `NVARCHAR` / `NCHAR`。
- `DATETIME` / `TIMESTAMP` 转换为 `DATETIME2`。
- `TEXT` 系列转换为 `NVARCHAR(MAX)`，`BLOB` 系列转换为 `VARBINARY(MAX)`。
- `BOOLEAN` 转换为 `BIT`。
- `AUTO_INCREMENT` 转换为 `IDENTITY(1,1)`。
- `MODIFY COLUMN` 转换为 `ALTER COLUMN`，但只能包含 `NULL` / `NOT NULL` 修饰。
- 生成列转换为 `AS (...)`；MySQL `STORED` 转换为 `PERSISTED`。
- 列、表、索引重命名转换为 `EXEC sp_rename`。
- `ADD COLUMN` 转换为 SQL Server 接受的 `ADD`。
- 视图使用 `CREATE VIEW` / `ALTER VIEW`；`CREATE OR REPLACE VIEW` 转换为 `CREATE OR ALTER VIEW`。
- `DROP FOREIGN KEY name` 转换为 `DROP CONSTRAINT name`。
- 拒绝 `CREATE TABLE ... LIKE`、CTAS、`CHANGE COLUMN`、`DROP PRIMARY KEY`、多表删表、多表重命名/索引重命名混合动作和表选项。

### SQLite

SQLite 没有固定列类型，因此 dream-orm 把 MySQL 类型归类到四种亲和类型：

| MySQL 类型 | SQLite 输出 |
| --- | --- |
| 整数、`BOOLEAN`、`YEAR` | `INTEGER` |
| 浮点、`DECIMAL`、`NUMERIC` | `NUMERIC` |
| 字符串、日期时间、`JSON` | `TEXT` |
| 二进制和 BLOB | `BLOB` |

`AUTO_INCREMENT` 会转换为 SQLite 唯一支持的形式：

```sql
-- 输入
CREATE TABLE account(
  id BIGINT NOT NULL AUTO_INCREMENT,
  name VARCHAR(64),
  PRIMARY KEY (id)
);

-- SQLite
CREATE TABLE "account"(
  "id" INTEGER NOT NULL PRIMARY KEY AUTOINCREMENT,
  "name" TEXT
);
```

仅支持单列整数主键自增。联合主键、未声明主键、非整数类型自增以及在 `ALTER TABLE ADD COLUMN` 中声明自增/主键/唯一约束都会报错。

SQLite 的 `ALTER TABLE DROP COLUMN` 与 `RENAME COLUMN` 依赖 SQLite 3.35/3.25+；建议使用 3.44+。

SQLite 还支持 CTAS、普通视图、函数索引、单表 `RENAME TABLE`、生成列（3.31+）以及经过 AST 翻译的列级 `REFERENCES`；不支持 `CREATE TABLE ... LIKE`，应使用 CTAS 或原生 SQL。

### 达梦

达梦方言支持常见关系型建表、单动作修改、索引和删表：

- `BOOLEAN` 转换为 `BIT`。
- `DATETIME` 转换为 `TIMESTAMP`。
- `TEXT` 系列转换为 `CLOB`，`BLOB` 系列转换为 `BLOB`。
- `AUTO_INCREMENT` 转换为 `IDENTITY(1,1)`。
- `DROP INDEX ... ON table` 输出为 `DROP INDEX name`。
- `RENAME INDEX` 转换为 `ALTER INDEX ... RENAME TO`。
- 不支持 `IF [NOT] EXISTS`、多表删表和多动作 `ALTER TABLE`。

### ClickHouse、Doris 与 StarRocks

这三类分析库的建表语义不能由普通 MySQL 表定义无损推导：

- ClickHouse 需要明确声明表引擎、排序键或分区策略。
- Doris / StarRocks 需要数据模型、Primary/Unique/Aggregate/DUPLICATE KEY、分桶键等表设计。

因此当前只放行语义明确的：

- `CREATE DATABASE [IF NOT EXISTS]`
- `DROP DATABASE [IF EXISTS]`
- 单表 `DROP TABLE [IF EXISTS]`
- `TRUNCATE TABLE`

MySQL 式 `CREATE TABLE`、`ALTER TABLE`、`CREATE/DROP INDEX` 会明确拒绝。请使用 `JdbcMapper` 或原生 JDBC 执行对应数据库专用 DDL。

### IoTDB 与 TDengine

`ToIoTDB` 和 `ToTdEngine` 不提供 MySQL 关系型 DDL 翻译，建表语句会直接抛出 `AntlrException`。时序库表结构请使用各自原生工具或数据库专有 SQL 提前创建。

## AST 与表达式翻译

DDL 中的以下内容已经结构化：

- 表名、列名、约束名、索引名、引用表、引用列和 `AFTER` 列位置使用 AST 标识符。
- 列类型拆分为类型名和参数。
- 列修饰使用类型化的 `ColumnModifier`，不再通过字符串前缀判断。
- `DEFAULT`、`CHECK`、`ON UPDATE`、`ALTER COLUMN SET DEFAULT` 和生成列表达式解析成现有 SQL 表达式 AST。
- CTAS 的 `SELECT` / `WITH` 查询直接复用完整查询 AST。
- 视图查询、函数索引表达式和分区表达式/分区值复用表达式 AST。
- 列级和表级外键动作使用结构化字段。

因此表达式中的函数和标识符会继续参与方言翻译。例如：

```sql
CREATE TABLE account(
  name VARCHAR(64) NOT NULL DEFAULT (IFNULL('anonymous','x')),
  slug VARCHAR(64) GENERATED ALWAYS AS (LOWER(`name`)) STORED,
  CONSTRAINT chk_name CHECK (`name`<>'')
);
```

转换为 PostgreSQL 时，`IFNULL` 会转换为 `COALESCE`，反引号标识符转换为双引号，生成列转换为 `STORED`，CHECK 表达式也会使用 PostgreSQL 标识符引用。

仍需要注意：

- 函数是否允许用于默认值、CHECK 或生成列由目标数据库决定。例如 PostgreSQL 生成列只能使用 IMMUTABLE 表达式，数据库会拒绝 `NOW()` 等易变函数。
- MySQL 非字面量默认表达式通常需要写为 `DEFAULT (IFNULL(...))`，括号会作为表达式 AST 保留。
- 索引列支持普通列、可选前缀长度、`ASC` / `DESC` 和函数/表达式索引。
- 类型映射保证目标语法可解析，不代表两个数据库的精度、长度和范围完全一致；例如 `BINARY(n)` 转换到无定长填充语义的类型时应以业务约束为准。

## 当前未覆盖

以下 DDL 语法尚未纳入当前 AST：

- 触发器、存储过程、函数和事件
- `SUBPARTITION`
- 分区表选项和分区交换语句
- 未列出的低频 `ALTER TABLE` 运维动作，例如 `ORDER BY`、`FORCE`、`DISABLE/ENABLE KEYS`

这些语句可以继续通过原生 JDBC 执行；是否纳入 AST 取决于跨方言能否给出明确、可验证的翻译边界。

## 测试与验证

`dream-orm-tests` 中的 DDL 测试分为三层：

- `DdlSyntaxTest` / `DdlDialectTest`：解析、AST、方言转换和拒绝边界。
- `DdlIntegrationTest`：H2 与 SQLite 真实执行，覆盖 Session、Mapper、Command、缓存、视图、自增、生成列、函数索引和 CTAS。
- `DdlContainerIntegrationTest`：MySQL 8.4 与 PostgreSQL 16 容器执行，验证真实类型、IDENTITY、生成列、表达式翻译、视图、函数索引、索引选项、`CHECK ENFORCED`、`ALTER TABLE`、索引重命名、`LIKE`、CTAS、`RENAME TABLE`、分区和 `ALTER DATABASE`。

默认回归：

```bash
mvn -pl dream-orm-tests -am test
```

开启真实数据库容器测试：

```bash
mvn -Pddl-integration -pl dream-orm-tests -am \
  -Dtest=DdlContainerIntegrationTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

需要本机 Docker。macOS Docker Desktop 若未被 Testcontainers 自动识别，可设置：

```bash
export DOCKER_HOST=unix://$HOME/.docker/run/docker.sock
```

## 相关

- [MySQL 风格 SQL 兼容](/reference/sql-compatibility)
- [方言兼容矩阵](/reference/dialect-matrix)
- [Mapper 接口操作](/usage/mapper)
- [方言与 SQL 翻译](/core/dialect)
