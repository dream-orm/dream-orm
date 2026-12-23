package com.dream.tests.integration;

import com.dream.drive.factory.DefaultDriveFactory;
import com.dream.drive.transaction.TransManager;
import com.dream.jdbc.mapper.DefaultJdbcMapper;
import com.dream.jdbc.mapper.JdbcMapper;
import com.dream.system.config.Page;
import com.dream.template.mapper.TemplateMapper;
import com.dream.tests.fixtures.db.Account;
import com.dream.tests.fixtures.db.AccountMapper;
import com.dream.tests.fixtures.db.AccountQuery;
import com.dream.tests.fixtures.db.UniqueAccount;
import com.dream.util.exception.DreamRunTimeException;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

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
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * H2 真实数据库操作测试。
 *
 * <p>重点覆盖模板查询、原始 SQL 和 JDBC Mapper 在真实连接上的行为，包括空结果、
 * 受影响行数、特殊字符、分页边界、事务原子性和数据库约束异常后的恢复。</p>
 */
class H2DatabaseOperationTest {
    private JdbcDataSource dataSource;
    private DefaultDriveFactory drive;
    private TemplateMapper templateMapper;
    private JdbcMapper jdbcMapper;

    @BeforeEach
    void createDatabase() throws Exception {
        dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:operation_"
                + UUID.randomUUID().toString().replace("-", "")
                + ";MODE=MySQL;DB_CLOSE_DELAY=-1");
        dataSource.setUser("sa");
        dataSource.setPassword("");
        try (Connection connection = dataSource.getConnection();
             Statement statement = connection.createStatement()) {
            statement.execute("create table account ("
                    + "id bigint auto_increment primary key,"
                    + "name varchar(64),"
                    + "age int"
                    + ")");
            statement.execute("create table unique_account (name varchar(64) primary key)");
        }
        drive = new DefaultDriveFactory(
                dataSource,
                Collections.singletonList(Account.class.getPackage().getName()),
                Collections.singletonList(AccountMapper.class.getPackage().getName())
        );
        templateMapper = drive.templateMapper();
        jdbcMapper = new DefaultJdbcMapper(drive.session());
    }

    @Test
    void templateCrudDistinguishesMissingRowsAndUpdateNullSemantics() {
        Account alice = new Account("Alice", 28);
        Object generatedId = templateMapper.insertFetchKey(alice);

        assertNotNull(generatedId);
        assertEquals(alice.getId(), ((Number) generatedId).longValue());
        assertEquals("Alice", templateMapper.selectById(Account.class, alice.getId()).getName());
        assertNull(templateMapper.selectById(Account.class, Long.MAX_VALUE));
        assertTrue(templateMapper.existById(Account.class, alice.getId()));
        assertFalse(templateMapper.existById(Account.class, Long.MAX_VALUE));

        Account replacement = new Account("Alice Replaced", 29);
        replacement.setId(alice.getId());
        assertEquals(1, templateMapper.updateById(replacement));

        Account sparse = new Account();
        sparse.setId(alice.getId());
        sparse.setName("Alice Sparse");
        assertEquals(1, templateMapper.updateNonById(sparse));
        Account updated = templateMapper.selectById(Account.class, alice.getId());
        assertEquals("Alice Sparse", updated.getName());
        assertEquals(Integer.valueOf(29), updated.getAge());

        Account missing = new Account("Nobody", 1);
        missing.setId(Long.MAX_VALUE);
        assertEquals(0, templateMapper.updateById(missing));
        assertEquals(0, templateMapper.deleteById(Account.class, Long.MAX_VALUE));

        assertEquals(1, templateMapper.deleteById(Account.class, alice.getId()));
        assertEquals(0, templateMapper.deleteById(Account.class, alice.getId()));
        assertNull(templateMapper.selectById(Account.class, alice.getId()));

        Account bob = new Account("Bob", 35);
        templateMapper.insertFetchKey(bob);
        assertEquals(1, templateMapper.delete(bob));
        assertEquals(0, templateMapper.delete(bob));
        assertNull(templateMapper.selectById(Account.class, bob.getId()));
    }

    @Test
    void primaryKeyCollectionsAndBatchOperationsHandleHitsMissesAndEmptyInputs() {
        assertTrue(templateMapper.selectByIds(Account.class, Collections.emptyList()).isEmpty());
        assertTrue(templateMapper.selectByIds(Account.class, null).isEmpty());
        assertEquals(0, templateMapper.deleteByIds(Account.class, Collections.emptyList()));
        assertTrue(templateMapper.batchInsert(Collections.emptyList()).isEmpty());
        assertTrue(templateMapper.batchUpdateById(Collections.emptyList()).isEmpty());

        List<Account> inputs = Arrays.asList(
                new Account("one", 10),
                new Account("two", 20),
                new Account("three", 30)
        );
        List<Object> insertResults = templateMapper.batchInsert(inputs);
        assertEquals(1, insertResults.size());
        assertEquals(Integer.valueOf(3), templateMapper.selectCount(Account.class, new AccountQuery()));

        List<Account> stored = templateMapper.selectList(Account.class, new AccountQuery());
        Long firstId = findByName(stored, "one").getId();
        Long secondId = findByName(stored, "two").getId();
        Long thirdId = findByName(stored, "three").getId();

        List<Account> selected = templateMapper.selectByIds(
                Account.class,
                Arrays.asList(firstId, secondId, firstId, Long.MAX_VALUE)
        );
        assertEquals(2, selected.size());
        assertEquals(
                new HashSet<String>(Arrays.asList("one", "two")),
                names(selected)
        );

        Account first = findByName(stored, "one");
        Account second = findByName(stored, "two");
        first.setAge(11);
        second.setAge(21);
        List<Object> updateResults = templateMapper.batchUpdateById(Arrays.asList(first, second));
        assertEquals(1, updateResults.size());
        assertEquals(Integer.valueOf(11),
                templateMapper.selectById(Account.class, firstId).getAge());
        assertEquals(Integer.valueOf(21),
                templateMapper.selectById(Account.class, secondId).getAge());

        assertEquals(0, templateMapper.deleteByIds(
                Account.class,
                Arrays.asList(Long.MAX_VALUE, Long.MIN_VALUE)
        ));
        assertEquals(2, templateMapper.deleteByIds(
                Account.class,
                Arrays.asList(firstId, secondId, firstId)
        ));
        assertNull(templateMapper.selectById(Account.class, firstId));
        assertNull(templateMapper.selectById(Account.class, secondId));
        assertNotNull(templateMapper.selectById(Account.class, thirdId));
    }

    @Test
    void parameterizedConditionalDmlOnlyChangesMatchingRows() {
        templateMapper.batchInsert(Arrays.asList(
                new Account("Alice", 20),
                new Account("Bob", 30),
                new Account("Carol", 40)
        ));

        Map<String, Object> updateArgs = new HashMap<>();
        updateArgs.put("name", "Bob");
        updateArgs.put("age", 5);
        assertEquals(1, drive.session().execute(
                "update account set age=age+@arg(age) where name=@arg(name)",
                updateArgs
        ));
        assertEquals(Integer.valueOf(35), templateMapper.selectById(
                Account.class,
                templateMapper.selectOne(
                        Account.class,
                        new AccountQuery("Bob", null)
                ).getId()
        ).getAge());

        Map<String, Object> deleteArgs = new HashMap<>();
        deleteArgs.put("minimum", 40);
        assertEquals(1, drive.session().execute(
                "delete from account where age>=@arg(minimum)",
                deleteArgs
        ));

        updateArgs.put("name", "Missing");
        assertEquals(0, drive.session().execute(
                "update account set age=age+@arg(age) where name=@arg(name)",
                updateArgs
        ));
        deleteArgs.put("minimum", 1000);
        assertEquals(0, drive.session().execute(
                "delete from account where age>=@arg(minimum)",
                deleteArgs
        ));
        assertEquals(Integer.valueOf(2), templateMapper.selectCount(Account.class, new Object()));
        assertEquals(
                new HashSet<String>(Arrays.asList("Alice", "Bob")),
                names(templateMapper.selectList(Account.class, new Object()))
        );
    }

    @Test
    void jdbcMapperMapsScalarsBeansAndMapsAndBindsSpecialCharacters() {
        String specialName = "O'Reilly \\ 雪";
        assertEquals(1, jdbcMapper.execute(
                "insert into account(name,age) values(?,?)",
                specialName,
                40
        ));
        assertEquals(1, jdbcMapper.execute(
                "insert into account(name,age) values(?,?)",
                "No Age",
                null
        ));

        assertEquals(
                specialName,
                jdbcMapper.queryForObject(
                        "select name from account where age=?",
                        String.class,
                        40
                )
        );
        List<Long> allIds = jdbcMapper.queryForList(
                "select id from account order by id",
                Long.class
        );
        assertEquals(2, allIds.size());
        assertNotNull(jdbcMapper.queryForObject(
                "select id from account where name=?",
                Long.class,
                "No Age"
        ));

        Account bean = jdbcMapper.queryForObject(
                "select id,name,age from account where name=?",
                Account.class,
                specialName
        );
        assertEquals(Integer.valueOf(40), bean.getAge());
        List<Map> rows = jdbcMapper.queryForList(
                "select name,age from account order by id",
                Map.class
        );
        assertEquals(specialName, rows.get(0).get("NAME"));
        assertNull(rows.get(1).get("AGE"));

        assertNull(jdbcMapper.queryForObject(
                "select name from account where id=?",
                String.class,
                Long.MAX_VALUE
        ));
        assertTrue(jdbcMapper.queryForList(
                "select name from account where id=?",
                String.class,
                Long.MAX_VALUE
        ).isEmpty());
        assertEquals(0, jdbcMapper.execute(
                "update account set age=? where id=?",
                1,
                Long.MAX_VALUE
        ));

        DreamRunTimeException multiple = assertThrows(
                DreamRunTimeException.class,
                () -> jdbcMapper.queryForObject(
                        "select name from account order by id",
                        String.class
                )
        );
        assertEquals("数据存在多条", multiple.getMessage());
    }

    @Test
    void queriesAndPagingHandleEmptyResultsAndPageBoundaries() {
        assertNull(templateMapper.selectOne(Account.class, new AccountQuery("Nobody", null)));
        assertTrue(templateMapper.selectList(Account.class, new AccountQuery("Nobody", null)).isEmpty());
        assertEquals(Integer.valueOf(0), templateMapper.selectCount(
                Account.class,
                new AccountQuery("Nobody", null)
        ));
        assertFalse(templateMapper.exist(Account.class, new AccountQuery("Nobody", null)));

        templateMapper.batchInsert(Arrays.asList(
                new Account("Alice", 20),
                new Account("Bob", 30),
                new Account("Carol", 40),
                new Account("Dave", 50)
        ));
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
        assertEquals(Arrays.asList(20, 30), ages(first.getRows()));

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
        assertTrue(beyond.getRows().isEmpty());
    }

    @Test
    void transactionsCommitAllOperationsAndRollBackAllOperations() {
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

        Account victim = new Account("victim", 30);
        templateMapper.insertFetchKey(victim);
        DreamRunTimeException failure = assertThrows(
                DreamRunTimeException.class,
                () -> TransManager.exec(() -> {
                    templateMapper.insertFetchKey(new Account("rolled-back", 40));
                    baseline.setName("changed");
                    templateMapper.updateById(baseline);
                    templateMapper.deleteById(Account.class, victim.getId());
                    throw new IllegalStateException("force rollback");
                })
        );
        assertTrue(failure.getMessage().contains("已回滚"));

        assertEquals("baseline", templateMapper.selectById(
                Account.class,
                baseline.getId()
        ).getName());
        assertEquals(Integer.valueOf(11), templateMapper.selectById(
                Account.class,
                baseline.getId()
        ).getAge());
        assertNotNull(templateMapper.selectById(Account.class, victim.getId()));
        assertEquals(Integer.valueOf(0), templateMapper.selectCount(
                Account.class,
                new AccountQuery("rolled-back", null)
        ));
    }

    @Test
    void databaseConstraintFailureRollsBackAndLeavesLaterOperationsUsable() {
        templateMapper.insert(new UniqueAccount("taken"));

        assertThrows(
                DreamRunTimeException.class,
                () -> TransManager.exec(() -> {
                    templateMapper.insert(new UniqueAccount("temporary"));
                    jdbcMapper.execute(
                            "insert into unique_account(name) values(?)",
                            "taken"
                    );
                    return null;
                })
        );

        assertEquals(Integer.valueOf(1), templateMapper.selectCount(
                UniqueAccount.class,
                new Object()
        ));
        assertNull(jdbcMapper.queryForObject(
                "select name from unique_account where name=?",
                String.class,
                "temporary"
        ));
        templateMapper.insert(new UniqueAccount("after-recovery"));
        assertEquals(Integer.valueOf(2), templateMapper.selectCount(
                UniqueAccount.class,
                new Object()
        ));
        assertNotNull(jdbcMapper.queryForObject(
                "select name from unique_account where name=?",
                String.class,
                "taken"
        ));
    }

    private Account findByName(List<Account> accounts, String name) {
        for (Account account : accounts) {
            if (name.equals(account.getName())) {
                return account;
            }
        }
        throw new AssertionError("未查询到账号：" + name);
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
