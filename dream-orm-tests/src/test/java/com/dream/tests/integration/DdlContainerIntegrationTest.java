package com.dream.tests.integration;

import com.dream.antlr.sql.ToPostgreSQL;
import com.dream.drive.config.DreamProperties;
import com.dream.drive.factory.DefaultDriveFactory;
import com.dream.jdbc.mapper.DefaultJdbcMapper;
import com.dream.jdbc.mapper.JdbcMapper;
import com.dream.system.core.session.Session;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfSystemProperty;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.testcontainers.containers.MySQLContainer;
import org.testcontainers.containers.PostgreSQLContainer;
import org.testcontainers.junit.jupiter.Container;
import org.testcontainers.junit.jupiter.Testcontainers;

import javax.sql.DataSource;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * MySQL 与 PostgreSQL 真实数据库 DDL 集成测试。
 *
 * <p>默认测试不启动容器；使用 {@code -Pddl-integration} 或
 * {@code -Ddream.ddl.container=true} 开启，无 Docker 时由 Testcontainers 自动跳过。</p>
 */
@Testcontainers(disabledWithoutDocker = true)
@EnabledIfSystemProperty(named = "dream.ddl.container", matches = "true")
class DdlContainerIntegrationTest {

    @Container
    private static final MySQLContainer<?> MYSQL =
            new MySQLContainer<>("mysql:8.4")
                    .withDatabaseName("dream_ddl")
                    .withUsername("dream")
                    .withPassword("dream");

    @Container
    private static final PostgreSQLContainer<?> POSTGRESQL =
            new PostgreSQLContainer<>("postgres:16-alpine")
                    .withDatabaseName("dream_ddl")
                    .withUsername("dream")
                    .withPassword("dream");

    @Test
    void mysqlExecutesNativeAndTranslatedDdl() {
        Session session = session(
                dataSource(
                        MYSQL.getJdbcUrl(),
                        MYSQL.getUsername(),
                        MYSQL.getPassword()
                ),
                "com.dream.antlr.sql.ToMySQL"
        );
        JdbcMapper jdbc = new DefaultJdbcMapper(session);

        execute(
                session,
                "CREATE TABLE `ddl_account`("
                        + "`id` BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,"
                        + "`name` VARCHAR(64) NOT NULL "
                        + "DEFAULT (IFNULL('anonymous','x')),"
                        + "`slug` VARCHAR(64) GENERATED ALWAYS AS "
                        + "(LOWER(`name`)) STORED,"
                        + "`age` INT NOT NULL DEFAULT 18,"
                        + "`score` INT CHECK (`score`>=0) NOT ENFORCED,"
                        + "CONSTRAINT `chk_age` CHECK (`age`>=0)"
                        + ") ENGINE=InnoDB DEFAULT CHARSET=utf8mb4"
        );
        assertEquals(
                1,
                session.execute(
                        "INSERT INTO `ddl_account`(`name`,`age`,`score`) "
                                + "VALUES('Alice',20,-1)",
                        null
                )
        );
        assertEquals(
                "alice",
                jdbc.queryForObject(
                        "SELECT `slug` FROM `ddl_account` WHERE `id`=1",
                        String.class
                )
        );
        assertEquals(
                Integer.valueOf(-1),
                jdbc.queryForObject(
                        "SELECT `score` FROM `ddl_account` WHERE `id`=1",
                        Integer.class
                )
        );

        execute(
                session,
                "CREATE INDEX `idx_name` ON `ddl_account`(`name`) "
                        + "COMMENT 'name index' INVISIBLE"
        );
        execute(
                session,
                "CREATE INDEX `idx_lower_name` ON `ddl_account`"
                        + "((LOWER(`name`)))"
        );
        execute(
                session,
                "ALTER TABLE `ddl_account` "
                        + "RENAME INDEX `idx_name` TO `idx_account_name`"
        );
        execute(
                session,
                "ALTER TABLE `ddl_account` "
                        + "ALTER INDEX `idx_account_name` VISIBLE"
        );
        execute(
                session,
                "ALTER TABLE `ddl_account` ENGINE=InnoDB "
                        + "COMMENT='account table'"
        );
        execute(
                session,
                "ALTER TABLE `ddl_account` "
                        + "CONVERT TO CHARACTER SET utf8mb4 "
                        + "COLLATE utf8mb4_0900_ai_ci"
        );
        execute(
                session,
                "ALTER TABLE `ddl_account` "
                        + "MODIFY COLUMN `name` VARCHAR(100) NOT NULL "
                        + "DEFAULT (IFNULL('anonymous','x')),"
                        + "ALGORITHM=INPLACE,LOCK=NONE"
        );
        execute(
                session,
                "ALTER DATABASE `dream_ddl` "
                        + "CHARACTER SET utf8mb4 COLLATE utf8mb4_0900_ai_ci"
        );
        execute(
                session,
                "CREATE OR REPLACE ALGORITHM=MERGE SQL SECURITY INVOKER "
                        + "VIEW `ddl_account_view` AS "
                        + "SELECT `id`,`name` FROM `ddl_account` "
                        + "WHERE `age`>=18"
        );
        assertEquals(
                1L,
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM `ddl_account_view`",
                        Long.class
                )
        );
        execute(
                session,
                "ALTER ALGORITHM=TEMPTABLE VIEW `ddl_account_view` AS "
                        + "SELECT `id`,`name`,`age` FROM `ddl_account` "
                        + "WHERE `age`>=18"
        );
        assertEquals(
                1L,
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM `ddl_account_view`",
                        Long.class
                )
        );
        execute(session, "DROP VIEW `ddl_account_view`");
        execute(
                session,
                "CREATE TABLE `ddl_account_copy` LIKE `ddl_account`"
        );
        execute(
                session,
                "RENAME TABLE `ddl_account_copy` "
                        + "TO `ddl_account_archive`"
        );
        execute(
                session,
                "CREATE TABLE `ddl_active` ("
                        + "`id` BIGINT,`name` VARCHAR(64)) AS "
                        + "SELECT `id`,`name` FROM `ddl_account` "
                        + "WHERE `age`>=18"
        );
        assertEquals(
                1L,
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM `ddl_active`",
                        Long.class
                )
        );
        execute(
                session,
                "CREATE TABLE `ddl_events`(`id` BIGINT,`created_at` DATE) "
                        + "PARTITION BY HASH(`id`) PARTITIONS 4"
        );
        execute(
                session,
                "INSERT INTO `ddl_events`(`id`,`created_at`) "
                        + "VALUES(1,'2026-01-01')"
        );
        assertEquals(
                1L,
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM `ddl_events`",
                        Long.class
                )
        );
        execute(
                session,
                "CREATE TABLE `ddl_range_events`("
                        + "`id` BIGINT,`created_at` DATE) "
                        + "PARTITION BY RANGE (YEAR(`created_at`)) ("
                        + "PARTITION `p2024` VALUES LESS THAN (2025),"
                        + "PARTITION `p2025` VALUES LESS THAN (2026))"
        );
        execute(
                session,
                "ALTER TABLE `ddl_range_events` ADD PARTITION ("
                        + "PARTITION `p2026` VALUES LESS THAN (2027))"
        );
        execute(
                session,
                "ALTER TABLE `ddl_range_events` "
                        + "TRUNCATE PARTITION `p2024`"
        );
        execute(
                session,
                "ALTER TABLE `ddl_range_events` "
                        + "DROP PARTITION `p2024`"
        );
        execute(
                session,
                "ALTER TABLE `ddl_range_events` "
                        + "REORGANIZE PARTITION `p2026` INTO ("
                        + "PARTITION `p2026_a` VALUES LESS THAN (2027),"
                        + "PARTITION `pmax` VALUES LESS THAN MAXVALUE)"
        );
        session.execute("DROP TABLE `ddl_range_events`", null);
        session.execute("DROP TABLE `ddl_events`", null);
        session.execute("DROP TABLE `ddl_active`", null);
        session.execute("DROP TABLE `ddl_account_archive`", null);
        session.execute("DROP TABLE `ddl_account`", null);
    }

    @Test
    void postgresqlExecutesConvertedDdlAndAlterActions() {
        Session session = session(
                dataSource(
                        POSTGRESQL.getJdbcUrl(),
                        POSTGRESQL.getUsername(),
                        POSTGRESQL.getPassword()
                ),
                ToPostgreSQL.class.getName()
        );
        JdbcMapper jdbc = new DefaultJdbcMapper(session);

        execute(
                session,
                "CREATE TABLE account("
                        + "id BIGINT NOT NULL AUTO_INCREMENT PRIMARY KEY,"
                        + "name VARCHAR(64) NOT NULL "
                        + "DEFAULT (IFNULL('anonymous','x')),"
                        + "slug VARCHAR(64) GENERATED ALWAYS AS "
                        + "(LOWER(`name`)) STORED,"
                        + "age INT NOT NULL DEFAULT 18,"
                        + "nickname VARCHAR(32),"
                        + "CONSTRAINT chk_age CHECK (`age`>=0))"
        );
        assertEquals(
                1,
                session.execute(
                        "INSERT INTO account(name,age,nickname) "
                                + "VALUES('Alice',20,'alice')",
                        null
                )
        );
        assertEquals(
                "alice",
                jdbc.queryForObject(
                        "SELECT slug FROM account WHERE id=1",
                        String.class
                )
        );

        execute(
                session,
                "ALTER TABLE account MODIFY COLUMN nickname "
                        + "VARCHAR(64) NOT NULL "
                        + "DEFAULT (IFNULL('anonymous','x'))"
        );
        execute(
                session,
                "ALTER TABLE account RENAME COLUMN nickname TO display_name"
        );
        execute(
                session,
                "ALTER TABLE account MODIFY COLUMN display_name "
                        + "VARCHAR(96) NOT NULL "
                        + "DEFAULT (IFNULL('anonymous','x')),"
                        + "ALGORITHM=INPLACE,LOCK=NONE"
        );
        execute(
                session,
                "ALTER TABLE account ALTER COLUMN age "
                        + "SET DEFAULT IFNULL(21,18)"
        );
        assertEquals(
                "alice",
                jdbc.queryForObject(
                        "SELECT display_name FROM account WHERE id=1",
                        String.class
                )
        );

        execute(
                session,
                "CREATE INDEX idx_display_name "
                        + "ON account(display_name)"
        );
        execute(
                session,
                "CREATE INDEX idx_lower_name "
                        + "ON account((LOWER(`display_name`)))"
        );
        execute(
                session,
                "ALTER TABLE account RENAME INDEX "
                        + "idx_display_name TO idx_account_display_name"
        );
        execute(
                session,
                "CREATE TABLE account_copy LIKE account"
        );
        execute(
                session,
                "RENAME TABLE account_copy TO account_archive"
        );
        execute(
                session,
                "CREATE TABLE active_account AS "
                        + "SELECT id,display_name FROM account "
                        + "WHERE age>=18"
        );
        assertEquals(
                1L,
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM active_account",
                        Long.class
                )
        );
        execute(
                session,
                "CREATE OR REPLACE VIEW account_view AS "
                        + "SELECT id,display_name FROM account "
                        + "WHERE age>=18"
        );
        assertEquals(
                1L,
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM account_view",
                        Long.class
                )
        );
        execute(
                session,
                "ALTER VIEW account_view AS "
                        + "SELECT id,display_name,age FROM account "
                        + "WHERE age>=18"
        );
        assertEquals(
                1L,
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM account_view",
                        Long.class
                )
        );
        execute(session, "DROP VIEW account_view");
        assertTrue(
                jdbc.queryForObject(
                        "SELECT COUNT(*) FROM information_schema.columns "
                                + "WHERE table_name='account' "
                                + "AND column_name='slug'",
                        Long.class
                ) > 0
        );

        session.execute("DROP TABLE active_account", null);
        session.execute("DROP TABLE account_archive", null);
        session.execute("DROP TABLE account", null);
    }

    private Session session(DataSource dataSource, String toSQL) {
        DreamProperties properties = new DreamProperties();
        properties.setToSQL(toSQL);
        return new DefaultDriveFactory(
                dataSource,
                Collections.emptyList(),
                Collections.emptyList(),
                properties
        ).session();
    }

    private void execute(Session session, String sql) {
        session.execute(sql, null);
    }

    private DataSource dataSource(
            String url,
            String username,
            String password
    ) {
        return new DriverManagerDataSource(url, username, password);
    }
}
