package com.dream.tests.antlr;

import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.DefaultMyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.sql.ToMySQL;
import com.dream.antlr.sql.ToNativeSQL;
import com.dream.system.compile.DefaultCompileFactory;
import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.*;

class DdlSyntaxTest {

    @Test
    void classifiesDdlVerbsAsKeywords() {
        assertEquals(
                ExprType.CREATE,
                new ExprReader("create table account(id int)").push().getExprType()
        );
        assertEquals(
                ExprType.ALTER,
                new ExprReader("alter table account add column name varchar(32)")
                        .push()
                        .getExprType()
        );
        assertEquals(
                ExprType.DROP,
                new ExprReader("drop table account").push().getExprType()
        );
        assertEquals(
                ExprType.RENAME,
                new ExprReader("rename table account to account_v2")
                        .push()
                        .getExprType()
        );
        assertEquals(
                ExprType.TRUNCATE,
                new ExprReader("truncate table account").push().getExprType()
        );
        // TRUNCATE 同时是函数名，带括号时仍应交给函数解析器处理。
        assertEquals(
                ExprType.TRUNCATE,
                new ExprReader("truncate(1.25, 1)").push().getExprType()
        );
    }

    @Test
    void parsesViewAttributesAndCtasColumnDefinitions() throws Exception {
        assertEquals(
                "CREATE ALGORITHM=MERGE DEFINER='root'@'%' "
                        + "SQL SECURITY INVOKER VIEW `account_view` AS "
                        + "SELECT `id`,`name` FROM `account`",
                render(
                        "CREATE ALGORITHM=MERGE DEFINER='root'@'%' "
                                + "SQL SECURITY INVOKER VIEW account_view AS "
                                + "SELECT `id`,`name` FROM `account`",
                        new ToMySQL()
                )
        );
        assertEquals(
                "ALTER ALGORITHM=TEMPTABLE SQL SECURITY DEFINER "
                        + "VIEW `account_view` AS SELECT * FROM `account`",
                render(
                        "ALTER ALGORITHM=TEMPTABLE SQL SECURITY DEFINER "
                                + "VIEW account_view AS "
                                + "SELECT * FROM `account`",
                        new ToMySQL()
                )
        );
        assertEquals(
                "CREATE TABLE `copy_2`(`id` BIGINT NOT NULL,"
                        + "`name` VARCHAR(20)) AS "
                        + "SELECT `id`,`name` FROM `account`",
                render(
                        "CREATE TABLE copy_2 ("
                                + "id BIGINT NOT NULL,"
                                + "name VARCHAR(20)"
                                + ") AS SELECT `id`,`name` FROM `account`",
                        new ToMySQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> render(
                        "CREATE TABLE copy_3 (id,name) AS "
                                + "SELECT `id`,`name` FROM `account`",
                        new ToMySQL()
                )
        );
    }

    @Test
    void parsesAlterTableOperationalSyntax() throws Exception {
        assertEquals(
                "ALTER TABLE `account` ENGINE=InnoDB,"
                        + "CHARSET=utf8mb4,COMMENT='账号表'",
                render(
                        "ALTER TABLE account ENGINE=InnoDB "
                                + "DEFAULT CHARSET=utf8mb4 COMMENT='账号表'",
                        new ToMySQL()
                )
        );
        assertEquals(
                "ALTER TABLE `account` ALTER INDEX `idx_name` INVISIBLE",
                render(
                        "ALTER TABLE account "
                                + "ALTER INDEX idx_name INVISIBLE",
                        new ToMySQL()
                )
        );
        assertEquals(
                "ALTER TABLE `account` CONVERT TO CHARACTER SET UTF8MB4 "
                        + "COLLATE UTF8MB4_BIN",
                render(
                        "ALTER TABLE account "
                                + "CONVERT TO CHARACTER SET utf8mb4 "
                                + "COLLATE utf8mb4_bin",
                        new ToMySQL()
                )
        );
        assertEquals(
                "ALTER TABLE `orders` ADD PARTITION ("
                        + "PARTITION `p2026` VALUES LESS THAN (2027),"
                        + "PARTITION `pmax` VALUES LESS THAN MAXVALUE)",
                render(
                        "ALTER TABLE orders ADD PARTITION ("
                                + "PARTITION p2026 VALUES LESS THAN (2027),"
                                + "PARTITION pmax VALUES LESS THAN MAXVALUE)",
                        new ToMySQL()
                )
        );
        assertEquals(
                "ALTER TABLE `orders` DROP PARTITION `p2024`,`p2025`",
                render(
                        "ALTER TABLE orders DROP PARTITION p2024,p2025",
                        new ToMySQL()
                )
        );
        assertEquals(
                "ALTER TABLE `orders` REORGANIZE PARTITION "
                        + "`p2024`,`p2025` INTO ("
                        + "PARTITION `p2024_2025` VALUES LESS THAN (2026))",
                render(
                        "ALTER TABLE orders REORGANIZE PARTITION "
                                + "p2024,p2025 INTO ("
                                + "PARTITION p2024_2025 "
                                + "VALUES LESS THAN (2026))",
                        new ToMySQL()
                )
        );
        assertEquals(
                "ALTER TABLE `orders` TRUNCATE PARTITION `p2024`",
                render(
                        "ALTER TABLE orders TRUNCATE PARTITION p2024",
                        new ToMySQL()
                )
        );
    }

    @Test
    void parsesAndRendersCreateTableWithColumnsConstraintsAndOptions() throws Exception {
        String sql = "CREATE TABLE IF NOT EXISTS `account` ("
                + "`id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',"
                + "`name` VARCHAR(64) NOT NULL DEFAULT 'unknown',"
                + "`age` INT DEFAULT NULL,"
                + "`created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                + "PRIMARY KEY (`id`),"
                + "UNIQUE KEY `uk_name` (`name`),"
                + "KEY `idx_age` (`age`),"
                + "CONSTRAINT `fk_owner` FOREIGN KEY (`owner_id`) REFERENCES `user` (`id`) "
                + "ON DELETE CASCADE ON UPDATE RESTRICT,"
                + "CONSTRAINT `chk_age` CHECK (`age` >= 0)"
                + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4 COMMENT='账号表'";

        assertEquals(
                "CREATE TABLE IF NOT EXISTS `account`("
                        + "`id` BIGINT UNSIGNED NOT NULL AUTO_INCREMENT COMMENT '主键',"
                        + "`name` VARCHAR(64) NOT NULL DEFAULT 'unknown',"
                        + "`age` INT DEFAULT NULL,"
                        + "`created_at` DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,"
                        + "PRIMARY KEY (`id`),"
                        + "CONSTRAINT `uk_name` UNIQUE (`name`),"
                        + "KEY `idx_age` (`age`),"
                        + "CONSTRAINT `fk_owner` FOREIGN KEY (`owner_id`) REFERENCES `user`(`id`) "
                        + "ON DELETE CASCADE ON UPDATE RESTRICT,"
                        + "CONSTRAINT `chk_age` CHECK (`age`>=0)"
                        + ") ENGINE=InnoDB CHARSET=utf8mb4 COMMENT='账号表'",
                render(sql, new ToMySQL())
        );
    }

    @Test
    void parsesAlterTableActions() throws Exception {
        assertEquals(
                "ALTER TABLE `account` ADD COLUMN `email` VARCHAR(128) NULL AFTER `name`,"
                        + "DROP COLUMN `age`,"
                        + "MODIFY COLUMN `name` VARCHAR(100) NOT NULL,"
                        + "CHANGE COLUMN `code` `account_code` VARCHAR(32),"
                        + "RENAME COLUMN `old_name` TO `new_name`,"
                        + "ADD CONSTRAINT `uk_code` UNIQUE (`account_code`),"
                        + "DROP INDEX `idx_old`,"
                        + "RENAME TO `account_v2`",
                render("ALTER TABLE `account` "
                        + "ADD COLUMN `email` VARCHAR(128) NULL AFTER name,"
                        + "DROP COLUMN `age`,"
                        + "MODIFY COLUMN `name` VARCHAR(100) NOT NULL,"
                        + "CHANGE COLUMN `code` `account_code` VARCHAR(32),"
                        + "RENAME COLUMN `old_name` TO `new_name`,"
                        + "ADD CONSTRAINT `uk_code` UNIQUE (`account_code`),"
                        + "DROP INDEX `idx_old`,"
                        + "RENAME TO `account_v2`", new ToMySQL())
        );
    }

    @Test
    void parsesDropTruncateAndIndexStatements() throws Exception {
        assertEquals(
                "DROP TABLE IF EXISTS `account`,`account_detail` CASCADE",
                render("DROP TABLE IF EXISTS account,account_detail CASCADE", new ToMySQL())
        );
        assertEquals(
                "TRUNCATE TABLE `account`",
                render("TRUNCATE TABLE account", new ToMySQL())
        );
        assertEquals(
                "CREATE UNIQUE INDEX `uk_code` ON `account`(`code` DESC)",
                render("CREATE UNIQUE INDEX uk_code ON account(code DESC)", new ToMySQL())
        );
        assertEquals(
                "DROP INDEX `uk_code` ON `account`",
                render("DROP INDEX uk_code ON account", new ToMySQL())
        );
        assertEquals(
                "CREATE DATABASE IF NOT EXISTS `demo` CHARACTER SET=utf8mb4",
                render("CREATE DATABASE IF NOT EXISTS demo DEFAULT CHARACTER SET utf8mb4", new ToMySQL())
        );
        assertEquals(
                "DROP DATABASE IF EXISTS `demo`",
                render("DROP DATABASE IF EXISTS demo", new ToMySQL())
        );
    }

    @Test
    void nativeSqlKeepsMysqlStyleDdlUntranslated() throws Exception {
        assertEquals(
                "CREATE TABLE `account`(`id` INT)",
                render("CREATE TABLE account(id INT)", new ToNativeSQL())
        );
    }

    @Test
    void parsesIndexAlgorithmsSpecialIndexesAndGeneratedColumns() throws Exception {
        assertEquals(
                "CREATE UNIQUE INDEX `uk_code` USING BTREE ON `account`(`code` DESC)",
                render("CREATE UNIQUE INDEX uk_code USING BTREE ON account(code DESC)", new ToMySQL())
        );
        assertEquals(
                "CREATE INDEX `idx_name` USING HASH ON `account`(`name`)",
                render("CREATE INDEX idx_name ON account(name) USING HASH",
                        new ToMySQL())
        );
        assertEquals(
                "CREATE FULLTEXT INDEX `ft_body` ON `article`(`body`)",
                render("CREATE FULLTEXT INDEX ft_body ON article(body)", new ToMySQL())
        );
        assertEquals(
                "CREATE TABLE `article`(`title` VARCHAR(64) NOT NULL,"
                        + "`slug` VARCHAR(64) GENERATED ALWAYS AS (LOWER(`title`)) STORED,"
                        + "FULLTEXT KEY `ft_title` (`title`),"
                        + "SPATIAL KEY `sp_location` (`location`))",
                render("CREATE TABLE article("
                        + "title VARCHAR(64) NOT NULL,"
                        + "slug VARCHAR(64) GENERATED ALWAYS AS (lower(`title`)) STORED,"
                        + "FULLTEXT KEY ft_title(title),"
                        + "SPATIAL KEY sp_location(location))", new ToMySQL())
        );
    }

    @Test
    void supportsInlineKeyAutoIncrementAndSchemaQualifiedNames() throws Exception {
        assertEquals(
                "CREATE TABLE `demo`.`account`(`id` BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,"
                        + "`parent_id` BIGINT,"
                        + "CONSTRAINT `fk_parent` FOREIGN KEY (`parent_id`) REFERENCES `demo`.`parent`(`id`))",
                render("CREATE TABLE demo.account("
                                + "id BIGINT NOT NULL AUTO_INCREMENT KEY,"
                                + "parent_id BIGINT,"
                                + "CONSTRAINT fk_parent FOREIGN KEY(parent_id) REFERENCES demo.parent(id))",
                        new ToMySQL())
        );
    }

    @Test
    void parsesMysqlColumnAttributesAndTemporaryTables() throws Exception {
        assertEquals(
                "CREATE TEMPORARY TABLE `account_cache`("
                        + "`name` VARCHAR(64) CHARACTER SET UTF8MB4 COLLATE UTF8MB4_BIN "
                        + "BINARY NULL DEFAULT 'unknown' COMMENT '名称',"
                        + "`updated_at` TIMESTAMP(3) DEFAULT CURRENT_TIMESTAMP(3) "
                        + "ON UPDATE CURRENT_TIMESTAMP(3))",
                render("CREATE TEMPORARY TABLE account_cache("
                        + "name VARCHAR(64) CHARACTER SET utf8mb4 COLLATE utf8mb4_bin "
                        + "BINARY NULL DEFAULT 'unknown' COMMENT '名称',"
                        + "updated_at TIMESTAMP(3) DEFAULT CURRENT_TIMESTAMP(3) "
                        + "ON UPDATE CURRENT_TIMESTAMP(3))", new ToMySQL())
        );
        assertEquals(
                "DROP TEMPORARY TABLE `account_cache`",
                render("DROP TEMPORARY TABLE account_cache", new ToMySQL())
        );
    }

    @Test
    void parsesRemainingAlterTableConstraintActions() throws Exception {
        assertEquals(
                "ALTER TABLE `account` "
                        + "DROP CONSTRAINT `chk_age`,"
                        + "DROP PRIMARY KEY,"
                        + "DROP FOREIGN KEY `fk_owner`",
                render("ALTER TABLE account "
                        + "DROP CONSTRAINT chk_age,"
                        + "DROP PRIMARY KEY,"
                        + "DROP FOREIGN KEY fk_owner", new ToMySQL())
        );
    }

    @Test
    void parsesViewAndAlterDatabaseDdl() throws Exception {
        assertEquals(
                "CREATE OR REPLACE VIEW `account_view`(`id`,`name`) AS "
                        + "SELECT `id`,`name` FROM `account` WHERE `age`>=18 "
                        + "WITH LOCAL CHECK OPTION",
                render("CREATE OR REPLACE VIEW account_view(id,name) AS "
                                + "SELECT `id`,`name` FROM `account` WHERE `age`>=18 "
                                + "WITH LOCAL CHECK OPTION",
                        new ToMySQL())
        );
        assertEquals(
                "ALTER VIEW `account_view` AS SELECT * FROM account",
                render("ALTER VIEW account_view AS SELECT * FROM account",
                        new ToMySQL())
        );
        assertEquals(
                "DROP VIEW IF EXISTS `account_view`,`account_view2` CASCADE",
                render("DROP VIEW IF EXISTS account_view,account_view2 CASCADE",
                        new ToMySQL())
        );
        assertEquals(
                "ALTER DATABASE `demo` CHARACTER SET=utf8mb4 "
                        + "COLLATE=utf8mb4_bin",
                render("ALTER DATABASE demo "
                                + "CHARACTER SET utf8mb4 COLLATE utf8mb4_bin",
                        new ToMySQL())
        );
        assertEquals(
                "ALTER DATABASE CHARACTER SET=utf8mb4",
                render("ALTER DATABASE CHARACTER SET utf8mb4", new ToMySQL())
        );
    }

    @Test
    void parsesIndexOptionsFunctionalIndexesAndCheckEnforcement() throws Exception {
        assertEquals(
                "CREATE INDEX `idx_name` USING BTREE ON `account`(`name` DESC) "
                        + "COMMENT 'name index' VISIBLE KEY_BLOCK_SIZE=4",
                render("CREATE INDEX idx_name ON account(name DESC) "
                                + "USING BTREE COMMENT 'name index' "
                                + "VISIBLE KEY_BLOCK_SIZE=4",
                        new ToMySQL())
        );
        assertEquals(
                "CREATE INDEX `idx_lower_name` ON `account`"
                        + "((LOWER(`name`))) INVISIBLE",
                render("CREATE INDEX idx_lower_name ON account"
                                + "((LOWER(`name`))) INVISIBLE",
                        new ToMySQL())
        );
        assertEquals(
                "CREATE TABLE `account`(`id` BIGINT NOT NULL,"
                        + "`age` INT CHECK (`age`>=0) NOT ENFORCED,"
                        + "KEY `idx_name` (`name`) KEY_BLOCK_SIZE=8 INVISIBLE,"
                        + "CONSTRAINT `chk_id` CHECK (`id`>0) ENFORCED)",
                render("CREATE TABLE account("
                                + "id BIGINT NOT NULL,"
                                + "age INT CHECK (`age`>=0) NOT ENFORCED,"
                                + "KEY idx_name(name) KEY_BLOCK_SIZE=8 INVISIBLE,"
                                + "CONSTRAINT chk_id CHECK (`id`>0) ENFORCED)",
                        new ToMySQL())
        );
    }

    @Test
    void parsesAlterTableExecutionOptions() throws Exception {
        assertEquals(
                "ALTER TABLE `account` ADD COLUMN `age` INT,"
                        + "ALGORITHM=INPLACE,LOCK=NONE",
                render("ALTER TABLE account "
                                + "ADD COLUMN age INT,"
                                + "ALGORITHM=INPLACE,LOCK=NONE",
                        new ToMySQL())
        );
        assertEquals(
                "ALTER TABLE `account` ALGORITHM=COPY",
                render("ALTER TABLE account ALGORITHM=COPY", new ToMySQL())
        );
    }

    @Test
    void parsesMysqlTablePartitioning() throws Exception {
        assertEquals(
                "CREATE TABLE `orders`(`id` BIGINT,`created_at` DATE) "
                        + "PARTITION BY RANGE (YEAR(`created_at`)) ("
                        + "PARTITION `p2024` VALUES LESS THAN (2025),"
                        + "PARTITION `pmax` VALUES LESS THAN MAXVALUE)",
                render("CREATE TABLE orders(id BIGINT,created_at DATE) "
                                + "PARTITION BY RANGE (YEAR(`created_at`)) ("
                                + "PARTITION p2024 VALUES LESS THAN (2025),"
                                + "PARTITION pmax VALUES LESS THAN MAXVALUE)",
                        new ToMySQL())
        );
        assertEquals(
                "CREATE TABLE `tasks`(`id` BIGINT,`status` INT) "
                        + "PARTITION BY LIST (`status`) ("
                        + "PARTITION `p1` VALUES IN (1,2),"
                        + "PARTITION `p2` VALUES IN (3))",
                render("CREATE TABLE tasks(id BIGINT,status INT) "
                                + "PARTITION BY LIST (`status`) ("
                                + "PARTITION p1 VALUES IN (1,2),"
                                + "PARTITION p2 VALUES IN (3))",
                        new ToMySQL())
        );
        assertEquals(
                "CREATE TABLE `events`(`id` BIGINT) "
                        + "PARTITION BY HASH (id) PARTITIONS 4",
                render("CREATE TABLE events(id BIGINT) "
                                + "PARTITION BY HASH(id) PARTITIONS 4",
                        new ToMySQL())
        );
        assertEquals(
                "CREATE TABLE `events`(`id` BIGINT) PARTITION BY KEY()",
                render("CREATE TABLE events(id BIGINT) PARTITION BY KEY()",
                        new ToMySQL())
        );
        assertEquals(
                "CREATE TABLE `metrics`(`tenant_id` BIGINT,`created_at` DATE) "
                        + "PARTITION BY RANGE COLUMNS (`tenant_id`,`created_at`) ("
                        + "PARTITION `p0` VALUES LESS THAN (10,'2025-01-01'))",
                render("CREATE TABLE metrics(tenant_id BIGINT,created_at DATE) "
                                + "PARTITION BY RANGE COLUMNS(`tenant_id`,`created_at`) ("
                                + "PARTITION p0 VALUES LESS THAN (10,'2025-01-01'))",
                        new ToMySQL())
        );
    }

    @Test
    void parsesRenameTableLikeAsSelectAndAlterColumnDefault() throws Exception {
        assertEquals(
                "RENAME TABLE `account` TO `account_v2`,`profile` TO `profile_v2`",
                render("RENAME TABLE account TO account_v2,profile TO profile_v2",
                        new ToMySQL())
        );
        assertEquals(
                "CREATE TABLE `account_copy` LIKE `account`",
                render("CREATE TABLE account_copy LIKE account", new ToMySQL())
        );
        assertEquals(
                "CREATE TABLE `account_copy` LIKE `account`",
                render("CREATE TABLE account_copy(LIKE account)", new ToMySQL())
        );
        assertEquals(
                "CREATE TABLE `active_account` AS "
                        + "SELECT * FROM account WHERE age>=18",
                render("CREATE TABLE active_account AS "
                                + "SELECT * FROM account WHERE age>=18",
                        new ToMySQL())
        );
        assertEquals(
                "ALTER TABLE `account` RENAME INDEX `idx_old` TO `idx_new`",
                render("ALTER TABLE account RENAME INDEX idx_old TO idx_new",
                        new ToMySQL())
        );
        assertEquals(
                "ALTER TABLE `account` "
                        + "ALTER COLUMN `name` SET DEFAULT IFNULL('x','y'),"
                        + "ALTER COLUMN `age` DROP DEFAULT",
                render("ALTER TABLE account "
                                + "ALTER COLUMN name SET DEFAULT IFNULL('x','y'),"
                                + "ALTER COLUMN age DROP DEFAULT",
                        new ToMySQL())
        );
    }

    @Test
    void parsesExpressionBearingModifiersIntoAst() throws Exception {
        DdlStatement statement = (DdlStatement) compile(
                "CREATE TABLE account("
                        + "status INT DEFAULT IFNULL(NULL,1),"
                        + "created_at DATETIME DEFAULT CURRENT_TIMESTAMP(3),"
                        + "slug VARCHAR(64) GENERATED ALWAYS AS (LOWER(`name`)) STORED,"
                        + "CONSTRAINT chk_status CHECK (`status`>=0))"
        ).getStatement();
        DdlStatement.ColumnDefinition status = statement.getColumns().get(0);
        DdlStatement.ColumnModifier defaultModifier = status.getModifiers().get(0);
        assertEquals(
                DdlStatement.ColumnModifier.Type.DEFAULT,
                defaultModifier.getType()
        );
        assertNotSame(
                defaultModifier.getExpression(),
                statement.getConstraints().get(0).getCheckExpression()
        );
        assertTrue(defaultModifier.getExpression() != null);
        assertTrue(
                statement.getConstraints().get(0).getCheckExpression() != null
        );
        DdlStatement.ColumnModifier generated =
                statement.getColumns().get(2).getModifiers().get(0);
        assertEquals(
                DdlStatement.ColumnModifier.Type.GENERATED,
                generated.getType()
        );
        assertEquals("STORED", generated.getStorage());

        DdlStatement clone = statement.clone();
        assertNotSame(
                defaultModifier.getExpression(),
                clone.getColumns().get(0).getModifiers().get(0).getExpression()
        );
        assertNotSame(
                statement.getConstraints().get(0).getCheckExpression(),
                clone.getConstraints().get(0).getCheckExpression()
        );
        assertNotSame(
                generated.getExpression(),
                clone.getColumns().get(2).getModifiers().get(0).getExpression()
        );
    }

    @Test
    void rejectsUnknownModifiersAndTrailingSyntaxInsteadOfPassingThemThrough() {
        AntlrException unknownModifier = assertThrows(
                AntlrException.class,
                () -> render(
                        "CREATE TABLE account(id INT FROBNICATE)",
                        new ToMySQL()
                )
        );
        assertTrue(unknownModifier.getMessage().contains("不支持的列修饰"));

        AntlrException trailing = assertThrows(
                AntlrException.class,
                () -> render(
                        "CREATE TABLE account(id INT) TRAILING",
                        new ToMySQL()
                )
        );
        assertTrue(trailing.getMessage().contains("不支持的DDL表选项"));

        assertThrows(
                AntlrException.class,
                () -> render(
                        "CREATE TABLE account(id INT,)",
                        new ToMySQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> render(
                        "CREATE TABLE account(id)",
                        new ToMySQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> render(
                        "CREATE INDEX idx_name ON account(name,)",
                        new ToMySQL()
                )
        );
        assertThrows(
                AntlrException.class,
                () -> render(
                        "ALTER TABLE account ADD COLUMN age INT,",
                        new ToMySQL()
                )
        );
    }

    @Test
    void clonesDdlAstWithoutSharingMutableNodes() throws Exception {
        DdlStatement original = (DdlStatement) compile(
                "CREATE TABLE account("
                        + "id BIGINT NOT NULL AUTO_INCREMENT,"
                        + "name VARCHAR(64),"
                        + "PRIMARY KEY (id))"
        ).getStatement();
        DdlStatement clone = original.clone();

        assertNotSame(original, clone);
        assertNotSame(original.getColumns(), clone.getColumns());
        assertNotSame(original.getColumns().get(0), clone.getColumns().get(0));
        assertNotSame(
                original.getColumns().get(0).getName(),
                clone.getColumns().get(0).getName()
        );
        assertNotSame(
                original.getConstraints().get(0),
                clone.getConstraints().get(0)
        );

        clone.getColumns().get(0).addModifier(
                new DdlStatement.ColumnModifier(
                        DdlStatement.ColumnModifier.Type.NULL
                )
        );
        assertEquals(2, original.getColumns().get(0).getModifiers().size());
        assertEquals(3, clone.getColumns().get(0).getModifiers().size());
    }

    private String render(String sql, com.dream.antlr.sql.ToSQL toSQL) throws Exception {
        return toSQL.toStr(compile(sql), null, null);
    }

    private PackageStatement compile(String sql) throws Exception {
        DefaultCompileFactory factory = new DefaultCompileFactory();
        factory.setMyFunctionFactory(new DefaultMyFunctionFactory());
        return factory.compile(sql);
    }
}
