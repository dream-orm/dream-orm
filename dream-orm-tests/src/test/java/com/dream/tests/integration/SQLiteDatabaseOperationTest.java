package com.dream.tests.integration;

import com.dream.drive.config.DreamProperties;
import com.dream.drive.factory.DefaultDriveFactory;
import com.dream.drive.transaction.TransManager;
import com.dream.jdbc.mapper.DefaultJdbcMapper;
import com.dream.jdbc.mapper.JdbcMapper;
import com.dream.system.config.Page;
import com.dream.template.mapper.TemplateMapper;
import com.dream.tests.fixtures.db.Account;
import com.dream.tests.fixtures.db.AccountMapper;
import com.dream.tests.fixtures.db.AccountQuery;
import com.dream.util.exception.DreamRunTimeException;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.sqlite.SQLiteDataSource;

import java.nio.file.Path;
import java.sql.Connection;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;

/**
 * SQLite 真实文件数据库操作测试。
 *
 * <p>H2 验证的是 MySQL 兼容模式，本测试使用 SQLite 方言和 SQLite JDBC 驱动，
 * 确保主键回填、分页、批量操作和事务经过 SQL 翻译后仍能直接执行。</p>
 */
class SQLiteDatabaseOperationTest {
    @TempDir
    Path tempDirectory;

    private SQLiteDataSource dataSource;
    private DefaultDriveFactory drive;
    private TemplateMapper templateMapper;
    private JdbcMapper jdbcMapper;

    @BeforeEach
    void createDatabase() throws Exception {
        dataSource = new SQLiteDataSource();
        dataSource.setUrl("jdbc:sqlite:" + tempDirectory.resolve("operations.db").toAbsolutePath());
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("create table account ("
                    + "id integer primary key autoincrement,"
                    + "name varchar(64),"
                    + "age integer"
                    + ")");
        }

        DreamProperties properties = new DreamProperties();
        properties.setToSQL("com.dream.antlr.sql.ToSQLite");
        drive = new DefaultDriveFactory(
                dataSource,
                Collections.singletonList(Account.class.getPackage().getName()),
                Collections.singletonList(AccountMapper.class.getPackage().getName()),
                properties
        );
        templateMapper = drive.templateMapper();
        jdbcMapper = new DefaultJdbcMapper(drive.session());
    }

    @Test
    void crudAndAnnotatedQueriesExecuteThroughTheSQLiteDialect() {
        Account alice = new Account("Alice", 28);
        Object generatedId = templateMapper.insertFetchKey(alice);
        assertNotNull(generatedId);
        assertEquals(alice.getId(), ((Number) generatedId).longValue());

        Account inserted = templateMapper.selectById(Account.class, alice.getId());
        assertEquals("Alice", inserted.getName());
        assertEquals(Integer.valueOf(28), inserted.getAge());

        String specialName = "O'Reilly \\ 雪";
        templateMapper.batchInsert(Arrays.asList(
                new Account(specialName, 35),
                new Account("No Age", null)
        ));
        Account special = templateMapper.selectOne(
                Account.class,
                new AccountQuery(specialName, null)
        );
        assertEquals(Integer.valueOf(35), special.getAge());
        assertEquals(specialName, jdbcMapper.queryForObject(
                "select name from account where id=?",
                String.class,
                special.getId()
        ));
        assertEquals(Integer.valueOf(3), templateMapper.selectCount(Account.class, new Object()));

        Account sparse = new Account();
        sparse.setId(alice.getId());
        sparse.setName("Alice Updated");
        assertEquals(1, templateMapper.updateNonById(sparse));
        Account updated = templateMapper.selectById(Account.class, alice.getId());
        assertEquals("Alice Updated", updated.getName());
        assertEquals(Integer.valueOf(28), updated.getAge());

        List<Account> byIds = templateMapper.selectByIds(
                Account.class,
                Arrays.asList(alice.getId(), special.getId(), Long.MAX_VALUE)
        );
        assertEquals(
                new HashSet<String>(Arrays.asList("Alice Updated", specialName)),
                names(byIds)
        );
        assertEquals(2, templateMapper.deleteByIds(
                Account.class,
                Arrays.asList(alice.getId(), special.getId())
        ));
        assertNull(templateMapper.selectById(Account.class, alice.getId()));
        assertEquals(Integer.valueOf(1), templateMapper.selectCount(Account.class, new Object()));
    }

    @Test
    void batchUpdatesAndPagingBoundariesExecuteThroughTheSQLiteDialect() {
        templateMapper.batchInsert(Arrays.asList(
                new Account("one", 10),
                new Account("two", 20),
                new Account("three", 30),
                new Account("four", 40),
                new Account("five", 50)
        ));
        List<Account> accounts = templateMapper.selectList(Account.class, new AccountQuery());
        accounts.get(0).setAge(11);
        accounts.get(1).setAge(21);
        assertEquals(1, templateMapper.batchUpdateById(accounts.subList(0, 2)).size());
        assertEquals(Integer.valueOf(11),
                templateMapper.selectById(Account.class, accounts.get(0).getId()).getAge());
        assertEquals(Integer.valueOf(21),
                templateMapper.selectById(Account.class, accounts.get(1).getId()).getAge());

        Map<String, Object> args = new HashMap<>();
        args.put("minimum", 20);
        String sql = "select id,name,age from account "
                + "where age>=@arg(minimum) order by age";
        Page<Account> first = drive.session().selectPage(
                sql,
                args,
                new Page<Account>(1, 2),
                Account.class
        );
        assertEquals(4L, first.getTotal());
        assertEquals(Arrays.asList(21, 30), ages(first.getRows()));

        Page<Account> second = drive.session().selectPage(
                sql,
                args,
                new Page<Account>(2, 2),
                Account.class
        );
        assertEquals(4L, second.getTotal());
        assertEquals(Arrays.asList(40, 50), ages(second.getRows()));

        Page<Account> beyond = drive.session().selectPage(
                sql,
                args,
                new Page<Account>(3, 2),
                Account.class
        );
        assertEquals(4L, beyond.getTotal());
        assertEquals(0, beyond.getRows().size());
    }

    @Test
    void transactionsCommitAndRollBackTemplateAndJdbcOperations() {
        Account baseline = new Account("baseline", 10);
        templateMapper.insertFetchKey(baseline);

        Long committedId = TransManager.exec(() -> {
            Object id = templateMapper.insertFetchKey(new Account("committed", 20));
            baseline.setAge(11);
            assertEquals(1, templateMapper.updateById(baseline));
            return ((Number) id).longValue();
        });
        assertNotNull(templateMapper.selectById(Account.class, committedId));
        assertEquals(Integer.valueOf(11),
                templateMapper.selectById(Account.class, baseline.getId()).getAge());

        DreamRunTimeException failure = assertThrows(
                DreamRunTimeException.class,
                () -> TransManager.exec(() -> {
                    jdbcMapper.execute(
                            "insert into account(name,age) values(?,?)",
                            "rolled-back",
                            30
                    );
                    templateMapper.deleteById(Account.class, committedId);
                    baseline.setName("changed");
                    templateMapper.updateById(baseline);
                    throw new IllegalStateException("force rollback");
                })
        );
        assertTrueMessageContainsRollback(failure);

        assertEquals("baseline", templateMapper.selectById(
                Account.class,
                baseline.getId()
        ).getName());
        assertEquals(Integer.valueOf(11), templateMapper.selectById(
                Account.class,
                baseline.getId()
        ).getAge());
        assertNotNull(templateMapper.selectById(Account.class, committedId));
        assertNull(templateMapper.selectOne(
                Account.class,
                new AccountQuery("rolled-back", null)
        ));
    }

    private void assertTrueMessageContainsRollback(DreamRunTimeException exception) {
        if (!exception.getMessage().contains("已回滚")) {
            throw new AssertionError("异常信息未说明事务已回滚：" + exception.getMessage());
        }
    }

    private Set<String> names(Collection<Account> accounts) {
        Set<String> names = new HashSet<>();
        for (Account account : accounts) {
            names.add(account.getName());
        }
        return names;
    }

    private List<Integer> ages(Collection<Account> accounts) {
        List<Integer> ages = new ArrayList<>();
        for (Account account : accounts) {
            ages.add(account.getAge());
        }
        return ages;
    }
}
