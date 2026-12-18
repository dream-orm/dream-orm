package com.dream.tests.integration;

import com.dream.antlr.factory.DefaultMyFunctionFactory;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.sql.ToSQLite;
import com.dream.drive.factory.DefaultDriveFactory;
import com.dream.system.annotation.Mapper;
import com.dream.system.annotation.Sql;
import com.dream.system.cache.Cache;
import com.dream.system.cache.MemoryCache;
import com.dream.system.compile.DefaultCompileFactory;
import com.dream.system.core.session.Session;
import com.dream.util.exception.DreamRunTimeException;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * DDL 真实执行测试。
 * H2 覆盖 Session、Mapper、Command 分发和缓存失效链路；SQLite 覆盖方言改写后的可执行性。
 */
class DdlIntegrationTest {

    @Test
    void ddlExecutesThroughSessionMapperAndInvalidatesQueryCache() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:ddl_"
                + UUID.randomUUID().toString().replace("-", "")
                + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
        dataSource.setUser("sa");
        dataSource.setPassword("");

        DefaultDriveFactory drive = new CachingDrive(dataSource);
        drive.session().getConfiguration().addMapper(DdlMapper.class);
        DdlMapper mapper = drive.session().getMapper(DdlMapper.class);
        Session session = drive.session();

        assertEquals(0, mapper.createTable());
        assertEquals(
                1,
                session.execute(
                        "INSERT INTO `ddl_item`(`name`,`age`) "
                                + "VALUES('Alice',28)",
                        null
                )
        );
        assertEquals(1L, mapper.countItems());

        assertEquals(0, mapper.addEmailColumn());
        assertEquals(
                1,
                session.execute(
                        "INSERT INTO `ddl_item`(`name`,`age`,`email`) "
                                + "VALUES('Bob',35,'bob@example.com')",
                        null
                )
        );
        assertEquals(2L, mapper.countItems());
        assertEquals(0, mapper.createNameIndex());
        assertEquals(0, mapper.dropNameIndex());
        assertEquals(0, mapper.createItemView());
        assertEquals(2L, mapper.countItemView());
        assertEquals(0, mapper.dropItemView());
        assertThrows(DreamRunTimeException.class, mapper::countItemView);
        assertEquals(0, mapper.copyItems());
        assertEquals(2L, mapper.countCopiedItems());
        assertEquals(0, mapper.dropCopiedItems());

        assertEquals(0, mapper.truncateItems());
        assertEquals(0L, mapper.countItems());
        assertEquals(0, mapper.dropTable());
        assertThrows(DreamRunTimeException.class, mapper::countItems);
    }

    @Test
    void sqliteTranslatedDdlExecutesAgainstSqlite() throws Exception {
        try (Connection connection = DriverManager.getConnection("jdbc:sqlite::memory:");
             Statement statement = connection.createStatement()) {
            statement.execute(translateForSqlite(
                    "CREATE TABLE account("
                            + "id BIGINT NOT NULL AUTO_INCREMENT,"
                            + "name VARCHAR(64) NOT NULL,"
                            + "PRIMARY KEY(id))"
            ));
            statement.execute(
                    "INSERT INTO account(name) VALUES('Alice')"
            );
            try (ResultSet resultSet = statement.executeQuery(
                    "SELECT id,name FROM account"
            )) {
                resultSet.next();
                assertEquals(1L, resultSet.getLong(1));
                assertEquals("Alice", resultSet.getString(2));
            }

            statement.execute(translateForSqlite(
                    "ALTER TABLE account ADD COLUMN email VARCHAR(128)"
            ));
            statement.execute(translateForSqlite(
                    "CREATE INDEX idx_account_name ON account(name)"
            ));
            statement.execute(translateForSqlite(
                    "DROP INDEX idx_account_name ON account"
            ));
            statement.execute(translateForSqlite(
                    "CREATE INDEX idx_lower_name ON account((LOWER(`name`)))"
            ));
            statement.execute(translateForSqlite(
                    "DROP INDEX idx_lower_name ON account"
            ));
            statement.execute(translateForSqlite(
                    "CREATE VIEW account_names AS "
                            + "SELECT name FROM account WHERE id=1"
            ));
            try (ResultSet resultSet = statement.executeQuery(
                    "SELECT name FROM account_names"
            )) {
                resultSet.next();
                assertEquals("Alice", resultSet.getString(1));
            }
            statement.execute(translateForSqlite("DROP VIEW account_names"));
            statement.execute(translateForSqlite(
                    "UPDATE account SET email='alice@example.com' WHERE id=1"
            ));
            try (ResultSet resultSet = statement.executeQuery(
                    "SELECT email FROM account WHERE id=1"
            )) {
                resultSet.next();
                assertEquals("alice@example.com", resultSet.getString(1));
            }

            statement.execute(translateForSqlite(
                    "CREATE TABLE generated_account("
                            + "id INT PRIMARY KEY,"
                            + "name VARCHAR(64),"
                            + "upper_name VARCHAR(64) GENERATED ALWAYS AS "
                            + "(UPPER(`name`)) STORED)"
            ));
            statement.execute(
                    "INSERT INTO generated_account(id,name) VALUES(1,'Alice')"
            );
            try (ResultSet resultSet = statement.executeQuery(
                    "SELECT upper_name FROM generated_account WHERE id=1"
            )) {
                resultSet.next();
                assertEquals("ALICE", resultSet.getString(1));
            }

            statement.execute(translateForSqlite(
                    "CREATE TABLE active_account AS "
                            + "SELECT * FROM account WHERE id=1"
            ));
            statement.execute(translateForSqlite(
                    "RENAME TABLE active_account TO copied_account"
            ));
            try (ResultSet resultSet = statement.executeQuery(
                    "SELECT COUNT(*) FROM copied_account"
            )) {
                resultSet.next();
                assertEquals(1L, resultSet.getLong(1));
            }
            statement.execute(translateForSqlite(
                    "DROP TABLE copied_account"
            ));
            statement.execute(translateForSqlite(
                    "DROP TABLE generated_account"
            ));
            statement.execute(translateForSqlite("DROP TABLE account"));
        }
    }

    private String translateForSqlite(String sql) throws Exception {
        DefaultCompileFactory compileFactory = new DefaultCompileFactory();
        compileFactory.setMyFunctionFactory(new DefaultMyFunctionFactory());
        PackageStatement statement = compileFactory.compile(sql);
        return new ToSQLite().toStr(statement, null, null);
    }

    /**
     * H2 集成测试使用的 DDL 与查询映射。
     */
    @Mapper
    public interface DdlMapper {
        @Sql("CREATE TABLE `ddl_item`("
                + "`id` BIGINT AUTO_INCREMENT PRIMARY KEY,"
                + "`name` VARCHAR(64) NOT NULL,"
                + "`age` INT)")
        int createTable();

        @Sql("ALTER TABLE `ddl_item` ADD COLUMN `email` VARCHAR(128) NULL")
        int addEmailColumn();

        @Sql("CREATE INDEX `idx_ddl_item_name` ON `ddl_item`(`name`)")
        int createNameIndex();

        @Sql("DROP INDEX `idx_ddl_item_name` ON `ddl_item`")
        int dropNameIndex();

        @Sql("CREATE VIEW `ddl_item_view` AS "
                + "SELECT `id`,`name` FROM `ddl_item` WHERE `age`>=18")
        int createItemView();

        @Sql("SELECT COUNT(*) FROM `ddl_item_view`")
        long countItemView();

        @Sql("DROP VIEW `ddl_item_view`")
        int dropItemView();

        @Sql("CREATE TABLE `ddl_item_copy` AS "
                + "SELECT * FROM `ddl_item` WHERE `age`>=0")
        int copyItems();

        @Sql("SELECT COUNT(*) FROM `ddl_item_copy`")
        long countCopiedItems();

        @Sql("DROP TABLE `ddl_item_copy`")
        int dropCopiedItems();

        @Sql("SELECT COUNT(*) FROM `ddl_item`")
        long countItems();

        @Sql("TRUNCATE TABLE `ddl_item`")
        int truncateItems();

        @Sql("DROP TABLE `ddl_item`")
        int dropTable();
    }

    /**
     * 为测试启用全局缓存，验证 DDL 扫描出的表信息可以清除旧的查询结果。
     */
    private static final class CachingDrive extends DefaultDriveFactory {
        private CachingDrive(JdbcDataSource dataSource) {
            super(dataSource);
        }

        @Override
        protected Cache cache() {
            return new MemoryCache();
        }
    }
}
