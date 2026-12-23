package com.dream.tests.integration;

import com.dream.drive.factory.DefaultDriveFactory;
import com.dream.jdbc.core.StatementSetter;
import com.dream.jdbc.mapper.DefaultJdbcMapper;
import com.dream.jdbc.mapper.JdbcMapper;
import com.dream.jdbc.row.RowMapping;
import com.dream.tests.fixtures.db.Account;
import com.dream.tests.fixtures.db.AccountMapper;
import com.dream.util.exception.DreamRunTimeException;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link JdbcMapper} 全部公开数据库执行方法的 H2 集成测试。
 */
class H2JdbcMapperOperationTest {
    private JdbcMapper jdbcMapper;

    @BeforeEach
    void createDatabase() throws Exception {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:jdbc_operation_"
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
        }
        DefaultDriveFactory drive = new DefaultDriveFactory(
                dataSource,
                Collections.singletonList(Account.class.getPackage().getName()),
                Collections.singletonList(AccountMapper.class.getPackage().getName())
        );
        jdbcMapper = new DefaultJdbcMapper(drive.session());
    }

    @Test
    void executeSupportsBothParameterStylesAndEveryBatchOverload() {
        assertEquals(1, jdbcMapper.execute(
                "insert into account(name,age) values(?,?)",
                fixedSetter("Alice", 20)
        ));
        assertEquals(1, jdbcMapper.execute(
                "insert into account(name,age) values(?,?)",
                "Bob",
                30
        ));
        assertEquals(1, jdbcMapper.execute(
                "update account set age=? where name=?",
                fixedSetter(21, "Alice")
        ));
        assertEquals(
                Integer.valueOf(21),
                jdbcMapper.queryForObject(
                        "select age from account where name=?",
                        Integer.class,
                        "Alice"
                )
        );

        List<Account> defaultBatch = Arrays.asList(
                new Account("Carol", 31),
                new Account("Dave", 41)
        );
        List<Object> defaultResults = jdbcMapper.batchExecute(
                "insert into account(name,age) values(?,?)",
                defaultBatch,
                accountSetter()
        );
        assertEquals(1, defaultResults.size());
        assertEquals(2, ((int[]) defaultResults.get(0)).length);

        List<Account> sizedBatch = Arrays.asList(
                new Account("Erin", 51),
                new Account("Frank", 61),
                new Account("Grace", 71)
        );
        List<Object> sizedResults = jdbcMapper.batchExecute(
                "insert into account(name,age) values(?,?)",
                sizedBatch,
                accountSetter(),
                2
        );
        assertEquals(2, sizedResults.size());
        assertEquals(2, ((int[]) sizedResults.get(0)).length);
        assertEquals(1, ((int[]) sizedResults.get(1)).length);
        assertEquals(
                Integer.valueOf(7),
                jdbcMapper.queryForObject("select count(*) from account", Integer.class)
        );
    }

    @Test
    void everyQueryOverloadSupportsScalarsBeansMapsAndCustomMappings() {
        insertThreeAccounts();
        RowMapping<String> nameMapping = resultSet -> resultSet.getString(1);

        assertEquals(
                "Alice",
                jdbcMapper.queryForObject(
                        "select name from account where age=?",
                        String.class,
                        20
                )
        );
        assertEquals(
                "Bob",
                jdbcMapper.queryForObject(
                        "select name from account where age=?",
                        fixedSetter(30),
                        String.class
                )
        );
        assertEquals(
                "Carol",
                jdbcMapper.queryForObject(
                        "select name from account where age=?",
                        nameMapping,
                        40
                )
        );
        assertEquals(
                "Alice",
                jdbcMapper.queryForObject(
                        "select name from account where age=?",
                        fixedSetter(20),
                        nameMapping
                )
        );
        assertEquals(
                "Alice",
                jdbcMapper.queryForObject(
                        "select name from account where id=1",
                        nameMapping
                )
        );

        assertEquals(
                Arrays.asList("Alice", "Bob", "Carol"),
                jdbcMapper.queryForList(
                        "select name from account order by age",
                        String.class
                )
        );
        assertEquals(
                Arrays.asList("Bob", "Carol"),
                jdbcMapper.queryForList(
                        "select name from account where age>? order by age",
                        fixedSetter(20),
                        String.class
                )
        );
        assertEquals(
                Arrays.asList("Alice", "Bob", "Carol"),
                jdbcMapper.queryForList(
                        "select name from account order by age",
                        nameMapping
                )
        );
        assertEquals(
                Arrays.asList("Carol"),
                jdbcMapper.queryForList(
                        "select name from account where age>? order by age",
                        nameMapping,
                        30
                )
        );
        assertEquals(
                Arrays.asList("Bob"),
                jdbcMapper.queryForList(
                        "select name from account where age>? and age<? order by age",
                        fixedSetter(20, 40),
                        nameMapping
                )
        );

        Account bean = jdbcMapper.queryForObject(
                "select id,name,age from account where name=?",
                Account.class,
                "Alice"
        );
        assertEquals(Integer.valueOf(20), bean.getAge());
        List<Map> rows = jdbcMapper.queryForList(
                "select name,age from account order by age",
                Map.class
        );
        assertEquals("Carol", rows.get(2).get("NAME"));

        assertNull(jdbcMapper.queryForObject(
                "select name from account where age=?",
                String.class,
                99
        ));
        assertTrue(jdbcMapper.queryForList(
                "select name from account where age=?",
                String.class,
                99
        ).isEmpty());
        DreamRunTimeException multiple = assertThrows(
                DreamRunTimeException.class,
                () -> jdbcMapper.queryForObject("select name from account", String.class)
        );
        assertEquals("数据存在多条", multiple.getMessage());
    }

    @Test
    void tableMappedSelectInsertAndEveryUpdateMethodOperateOnTheDatabase() {
        assertEquals(1, jdbcMapper.insert(new Account("inserted", 18)));
        List<Object> insertResults = jdbcMapper.batchInsert(Arrays.asList(
                new Account("batch-one", 28),
                new Account("batch-two", 38)
        ));
        assertEquals(1, insertResults.size());
        assertEquals(2, ((int[]) insertResults.get(0)).length);

        Account inserted = jdbcMapper.selectOne(
                Account.class,
                "name=?",
                "inserted"
        );
        assertNotNull(inserted);
        assertEquals(Integer.valueOf(18), inserted.getAge());
        assertEquals(3, jdbcMapper.selectList(Account.class, null).size());
        assertEquals(2, jdbcMapper.selectList(Account.class, "age>=?", 28).size());
        DreamRunTimeException multiple = assertThrows(
                DreamRunTimeException.class,
                () -> jdbcMapper.selectOne(Account.class, "age>?", 0)
        );
        assertEquals("数据存在多条", multiple.getMessage());

        inserted.setAge(19);
        assertEquals(1, jdbcMapper.updateById(inserted));
        assertEquals(Integer.valueOf(19), jdbcMapper.selectOne(
                Account.class,
                "name=?",
                "inserted"
        ).getAge());

        Account sparse = new Account();
        sparse.setId(inserted.getId());
        sparse.setName("inserted-sparse");
        assertEquals(1, jdbcMapper.updateNonById(sparse));
        Account sparseUpdated = jdbcMapper.selectOne(
                Account.class,
                "name=?",
                "inserted-sparse"
        );
        assertEquals(Integer.valueOf(19), sparseUpdated.getAge());

        List<Account> remaining = jdbcMapper.selectList(
                Account.class,
                "name like ? order by id",
                "batch-%"
        );
        remaining.get(0).setAge(29);
        remaining.get(1).setAge(39);
        List<Object> updateResults = jdbcMapper.batchUpdateById(remaining);
        assertEquals(1, updateResults.size());
        assertEquals(2, ((int[]) updateResults.get(0)).length);
        assertEquals(Integer.valueOf(29), jdbcMapper.selectOne(
                Account.class,
                "name=?",
                "batch-one"
        ).getAge());
        assertEquals(Integer.valueOf(39), jdbcMapper.selectOne(
                Account.class,
                "name=?",
                "batch-two"
        ).getAge());
    }

    private void insertThreeAccounts() {
        jdbcMapper.batchExecute(
                "insert into account(name,age) values(?,?)",
                Arrays.asList(
                        new Account("Alice", 20),
                        new Account("Bob", 30),
                        new Account("Carol", 40)
                ),
                accountSetter()
        );
    }

    private StatementSetter accountSetter() {
        return (statement, mappedStatement) -> {
            Account account = (Account) mappedStatement.getArg();
            statement.setString(1, account.getName());
            statement.setInt(2, account.getAge());
        };
    }

    private StatementSetter fixedSetter(Object... args) {
        return (statement, mappedStatement) -> {
            for (int i = 0; i < args.length; i++) {
                statement.setObject(i + 1, args[i]);
            }
        };
    }
}
