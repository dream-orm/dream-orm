package com.dream.tests.integration;

import com.dream.drive.factory.DefaultDriveFactory;
import com.dream.flex.def.*;
import com.dream.flex.def.defaults.DefaultQueryDef;
import com.dream.flex.factory.DefaultFlexQueryFactory;
import com.dream.jdbc.mapper.DefaultJdbcMapper;
import com.dream.jdbc.mapper.JdbcMapper;
import com.dream.system.config.Command;
import com.dream.system.config.Page;
import com.dream.template.mapper.TemplateMapper;
import com.dream.template.validate.NotExistValidator;
import com.dream.template.validate.ValidatedRunTimeException;
import com.dream.tests.fixtures.db.*;
import com.dream.util.exception.DreamRunTimeException;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.math.BigDecimal;
import java.sql.Connection;
import java.sql.Statement;
import java.util.*;

import static org.junit.jupiter.api.Assertions.*;

/**
 * H2 端到端集成测试。
 * 在真实 H2 MySQL 模式数据库上验证 Session、Mapper、模板、Flex、JDBC 和事务的完整执行链路。
 */
class H2EndToEndTest {
    private TemplateMapper templateMapper;
    private DefaultDriveFactory drive;

    @BeforeEach
    void createDatabase() throws Exception {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:dream_" + UUID.randomUUID().toString().replace("-", "")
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
            statement.execute("create table numeric_account ("
                    + "score int,quota bigint,amount decimal(10,2))");
        }
        drive = new DefaultDriveFactory(
                dataSource,
                Collections.singletonList(Account.class.getPackage().getName()),
                Collections.singletonList(AccountMapper.class.getPackage().getName())
        );
        templateMapper = drive.templateMapper();
    }

    @Test
    void templateMapperCompletesTheFullCrudLifecycle() {
        Account input = new Account("Alice", 28);
        Object generatedId = templateMapper.insertFetchKey(input);
        assertTrue(generatedId instanceof Number);
        Long aliceId = ((Number) generatedId).longValue();
        assertEquals(aliceId, input.getId());

        Account inserted = templateMapper.selectById(Account.class, aliceId);
        assertNotNull(inserted);
        assertEquals("Alice", inserted.getName());
        assertEquals(Integer.valueOf(28), inserted.getAge());
        assertTrue(templateMapper.existById(Account.class, aliceId));

        templateMapper.insert(new Account("Bob", 35));
        List<Account> matched = templateMapper.selectList(
                Account.class,
                new AccountQuery("Alice", 20)
        );
        assertEquals(1, matched.size());
        assertEquals("Alice", matched.get(0).getName());
        assertEquals(Integer.valueOf(2), templateMapper.selectCount(Account.class, new AccountQuery()));

        Page<Account> page = templateMapper.selectPage(
                Account.class,
                new AccountQuery(),
                new Page<>(2, 1)
        );
        assertEquals(2L, page.getTotal());
        assertEquals(1, page.getRows().size());

        Account update = new Account();
        update.setId(aliceId);
        update.setName("Alice Updated");
        assertEquals(1, templateMapper.updateNonById(update));
        assertEquals("Alice Updated",
                templateMapper.selectById(Account.class, aliceId).getName());

        assertEquals(1, templateMapper.deleteById(Account.class, aliceId));
        assertFalse(templateMapper.existById(Account.class, aliceId));
    }

    @Test
    void templateMapperBatchInsertsAndBatchUpdates() {
        templateMapper.batchInsert(Arrays.asList(
                new Account("one", 10),
                new Account("two", 20),
                new Account("three", 30)
        ));
        List<Account> accounts = templateMapper.selectList(Account.class, new AccountQuery());
        assertEquals(3, accounts.size());

        accounts.get(0).setAge(11);
        accounts.get(1).setAge(21);
        templateMapper.batchUpdateById(accounts.subList(0, 2));

        assertEquals(Integer.valueOf(2), templateMapper.selectCount(
                Account.class,
                new AccountQuery(null, 15)
        ));
    }

    @Test
    void flexAndRawSessionQueriesUseTheSameTableMapping() {
        templateMapper.batchInsert(Arrays.asList(
                new Account("Alice", 28),
                new Account("Bob", 35),
                new Account("Alice", 40)
        ));

        DefaultQueryDef query = new DefaultQueryDef(new DefaultFlexQueryFactory());
        FromDef from = query.select(false,
                FunctionDef.column("id"),
                FunctionDef.column("name"),
                FunctionDef.column("age"));
        WhereDef where = from.from("account");
        HavingDef having = where.where(
                FunctionDef.column("name").eq("Alice")
        );
        LimitDef sorted = having.orderBy(FunctionDef.column("age").asc());
        QueryDef flexQuery = sorted;

        List<Account> flexResult = drive.flexMapper().selectList(flexQuery, Account.class);
        assertEquals(2, flexResult.size());
        assertEquals(Integer.valueOf(28), flexResult.get(0).getAge());
        assertEquals(Integer.valueOf(40), flexResult.get(1).getAge());

        Account arg = new Account();
        arg.setName("Bob");
        List<Account> sessionResult = drive.session().selectList(
                "select id,name,age from account where name=@arg(name)",
                arg,
                Account.class
        );
        assertEquals(1, sessionResult.size());
        assertEquals("Bob", sessionResult.get(0).getName());
    }

    @Test
    void flexExistsKeepsTheOriginalQueryReusable() {
        templateMapper.batchInsert(Arrays.asList(
                new Account("Alice", 28),
                new Account("Alice", 40)
        ));
        QueryDef query = flexQueryByFullColumns("Alice");

        assertTrue(drive.flexMapper().exists(query));
        assertFalse(drive.flexMapper().exists(flexQueryByFullColumns("Nobody")));

        List<Account> accounts = drive.flexMapper().selectList(query, Account.class);
        assertEquals(2, accounts.size());
        assertEquals(
                new HashSet<>(Arrays.asList(28, 40)),
                new HashSet<>(Arrays.asList(accounts.get(0).getAge(), accounts.get(1).getAge()))
        );
        assertTrue(accounts.stream().allMatch(account -> "Alice".equals(account.getName())));
    }

    @Test
    void flexWithCteExecutesAsAStandardSelect() {
        templateMapper.batchInsert(Arrays.asList(
                new Account("Alice", 28),
                new Account("Alice", 40),
                new Account("Bob", 35)
        ));
        QueryDef active = flexQueryByFullColumns("Alice");
        QueryDef main = (QueryDef) FunctionDef.select(
                "id",
                "name",
                "age"
        ).from("active");
        QueryDef withQuery = FunctionDef.with("active", active)
                .query(main);

        List<Account> accounts = drive.flexMapper().selectList(
                withQuery,
                Account.class
        );

        assertEquals(2, accounts.size());
        assertTrue(
                accounts.stream().allMatch(
                        account -> "Alice".equals(account.getName())
                )
        );
    }

    @Test
    void flexExistsSupportsUnionQueriesWithoutChangingThem() {
        templateMapper.batchInsert(Arrays.asList(
                new Account("Alice", 28),
                new Account("Bob", 35)
        ));
        QueryDef unionQuery = flexUnionQueryByFullColumns("Alice", "Bob");

        assertTrue(drive.flexMapper().exists(unionQuery));

        List<Account> accounts = drive.flexMapper().selectList(unionQuery, Account.class);
        assertEquals(2, accounts.size());
        assertEquals(
                new HashSet<>(Arrays.asList("Alice", "Bob")),
                new HashSet<>(Arrays.asList(accounts.get(0).getName(), accounts.get(1).getName()))
        );
    }

    @Test
    void singleResultQueriesRejectMoreThanOneRow() {
        templateMapper.batchInsert(Arrays.asList(
                new Account("Alice", 28),
                new Account("Alice", 40)
        ));

        DreamRunTimeException templateException = assertThrows(
                DreamRunTimeException.class,
                () -> templateMapper.selectOne(Account.class, new AccountQuery("Alice", null))
        );
        assertEquals("单条查询结果超过一条", templateException.getMessage());

        DreamRunTimeException flexException = assertThrows(
                DreamRunTimeException.class,
                () -> drive.flexMapper().selectOne(flexQueryByFullColumns("Alice"), Account.class)
        );
        assertEquals("单条查询结果超过一条", flexException.getMessage());
    }

    @Test
    void flexSelectPageDefaultsANullPage() {
        templateMapper.batchInsert(Arrays.asList(
                new Account("Alice", 28),
                new Account("Bob", 35)
        ));

        Page<Account> page = drive.flexMapper().selectPage(
                flexQueryByFullColumns("Alice"),
                Account.class,
                null
        );

        assertNotNull(page);
        assertEquals(1L, page.getTotal());
        assertEquals(1, page.getRows().size());
    }

    @Test
    void flexWindowFunctionExecutesThroughH2() {
        templateMapper.batchInsert(Arrays.asList(
                new Account("Alice", 28),
                new Account("Bob", 35),
                new Account("Carol", 41)
        ));
        QueryDef query = FunctionDef.select(
                        FunctionDef.rowNumber()
                                .over(FunctionDef.window()
                                        .orderBy(FunctionDef.column("age").asc()))
                )
                .from("account")
                .orderBy(FunctionDef.column("age").asc());

        List<Long> ranks = drive.flexMapper().selectList(query, Long.class);

        assertEquals(Arrays.asList(1L, 2L, 3L), ranks);
    }

    @Test
    void directJdbcMapperSupportsRawSqlAndTableMappedOperations() {
        JdbcMapper jdbcMapper = new DefaultJdbcMapper(drive.session());
        assertEquals(2, jdbcMapper.execute(
                "insert into account(name,age) values(?,?), (?,?)",
                "Carol",
                31,
                "Dave",
                44
        ));

        assertEquals("Carol", jdbcMapper.queryForObject(
                "select name from account where age=?",
                String.class,
                31
        ));
        List<Map> rows = jdbcMapper.queryForList(
                "select name,age from account order by age",
                Map.class
        );
        assertEquals(2, rows.size());
        assertEquals("Carol", rows.get(0).get("NAME"));

        List<Account> accounts = jdbcMapper.selectList(Account.class, null);
        assertEquals(2, accounts.size());
        Account account = accounts.get(0);
        account.setAge(32);
        assertEquals(1, jdbcMapper.updateById(account));

        Account sparse = new Account();
        sparse.setId(account.getId());
        sparse.setName("Carol Updated");
        assertEquals(1, jdbcMapper.updateNonById(sparse));
        assertEquals("Carol Updated",
                jdbcMapper.queryForObject(
                        "select name from account where id=?",
                        String.class,
                        account.getId()
                ));
    }

    @Test
    void notExistValidationRunsBeforeInsert() {
        templateMapper.insert(new UniqueAccount("taken"));

        ValidatedRunTimeException exception = assertThrows(
                ValidatedRunTimeException.class,
                () -> templateMapper.insert(new UniqueAccount("taken"))
        );

        assertEquals("账号已存在", exception.getMessage());
        assertEquals(Integer.valueOf(1),
                templateMapper.selectCount(UniqueAccount.class, new Object()));
    }

    @Test
    void notExistValidationOnlyActivatesForInsert() throws Exception {
        Field field = UniqueAccount.class.getDeclaredField("name");
        NotExistValidator validator = new NotExistValidator();

        assertTrue(validator.isValid(
                drive.session(),
                UniqueAccount.class,
                field,
                Command.INSERT
        ));
        assertFalse(validator.isValid(
                drive.session(),
                UniqueAccount.class,
                field,
                Command.UPDATE
        ));
        assertFalse(validator.isValid(
                drive.session(),
                UniqueAccount.class,
                field,
                Command.DELETE
        ));
    }

    @Test
    void numericAnnotationValidationWorksForIntegerLongAndBigDecimalFields() {
        templateMapper.insert(new NumericAccount(5, 50L, new BigDecimal("12.50")));
        assertEquals(
                Integer.valueOf(1),
                templateMapper.selectCount(NumericAccount.class, new Object())
        );

        ValidatedRunTimeException integerFailure = assertThrows(
                ValidatedRunTimeException.class,
                () -> templateMapper.insert(new NumericAccount(-1, 50L, new BigDecimal("12.50")))
        );
        assertEquals("score min", integerFailure.getMessage());

        ValidatedRunTimeException longFailure = assertThrows(
                ValidatedRunTimeException.class,
                () -> templateMapper.insert(new NumericAccount(5, 101L, new BigDecimal("12.50")))
        );
        assertEquals("quota range", longFailure.getMessage());

        ValidatedRunTimeException decimalFailure = assertThrows(
                ValidatedRunTimeException.class,
                () -> templateMapper.insert(new NumericAccount(5, 50L, new BigDecimal("1.49")))
        );
        assertEquals("amount min", decimalFailure.getMessage());
    }

    @Test
    void annotatedMapperInterfaceRunsThroughTheSameH2Session() {
        templateMapper.batchInsert(Arrays.asList(
                new Account("Alice", 20),
                new Account("Alice", 30),
                new Account("Bob", 40)
        ));
        AccountMapper mapper = drive.session().getMapper(AccountMapper.class);

        List<Account> accounts = mapper.selectByName("Alice");

        assertEquals(2, accounts.size());
        assertEquals(Integer.valueOf(20), accounts.get(0).getAge());
        assertEquals(2, mapper.rename("Alice", "Alicia"));
        assertEquals(2, mapper.selectByName("Alicia").size());
    }

    @Test
    void mysqlUpsertExecutesThroughTheDreamSqlPipeline() {
        Map<String, Object> args = new HashMap<>();
        args.put("id", 100L);
        args.put("name", "Alice");
        args.put("age", 28);
        String sql = "INSERT INTO `account`(`id`,`name`,`age`)"
                + "VALUES(@arg(id),@arg(name),@arg(age))"
                + "ON DUPLICATE KEY UPDATE `name`=@arg(name),`age`=`age`+1";

        assertEquals(1, drive.session().execute(sql, args));

        args.put("name", "Alice Updated");
        assertTrue((Integer) drive.session().execute(sql, args) >= 1);

        DefaultJdbcMapper jdbcMapper = new DefaultJdbcMapper(drive.session());
        assertEquals(
                "Alice Updated",
                jdbcMapper.queryForObject(
                        "select name from account where id=?",
                        String.class,
                        100L
                )
        );
        assertEquals(
                Integer.valueOf(29),
                jdbcMapper.queryForObject(
                        "select age from account where id=?",
                        Integer.class,
                        100L
                )
        );
    }

    @Test
    void mysqlInsertSetAndOrderedUpdateExecuteThroughDream() {
        Map<String, Object> args = new HashMap<>();
        args.put("id", 200L);
        args.put("name", "Set Insert");
        args.put("age", 18);

        assertEquals(
                1,
                drive.session().execute(
                        "INSERT INTO `account` SET `id`=@arg(id),"
                                + "`name`=@arg(name),`age`=@arg(age)",
                        args
                )
        );

        args.put("name", "Ordered Update");
        assertEquals(
                1,
                drive.session().execute(
                        "UPDATE `account` SET `name`=@arg(name) "
                                + "WHERE `id`=@arg(id) ORDER BY `id` LIMIT 1",
                        args
                )
        );

        DefaultJdbcMapper jdbcMapper = new DefaultJdbcMapper(drive.session());
        assertEquals(
                "Ordered Update",
                jdbcMapper.queryForObject(
                        "select name from account where id=?",
                        String.class,
                        200L
                )
        );
    }

    @Test
    void recursiveCteExecutesThroughDreamWithPositionalParameters() {
        Map<String, Object> args = new HashMap<>();
        args.put("seed", 1);
        args.put("max", 4);
        List<Integer> values = drive.session().selectList(
                "WITH RECURSIVE seq(n) AS("
                        + "SELECT @arg(seed) UNION ALL "
                        + "SELECT n+1 FROM seq WHERE n<@arg(max)"
                        + ")SELECT n FROM seq ORDER BY n",
                args,
                Integer.class
        );

        assertEquals(Arrays.asList(1, 2, 3, 4), values);
    }

    private QueryDef flexQueryByFullColumns(String name) {
        DefaultQueryDef query = new DefaultQueryDef(new DefaultFlexQueryFactory());
        FromDef from = query.select(false,
                FunctionDef.column("id"),
                FunctionDef.column("name"),
                FunctionDef.column("age"));
        WhereDef where = from.from("account");
        return where.where(FunctionDef.column("name").eq(name));
    }

    private QueryDef flexUnionQueryByFullColumns(String firstName, String secondName) {
        QueryDef firstQuery = flexQueryByFullColumns(firstName);
        QueryDef secondQuery = flexQueryByFullColumns(secondName);
        UnionDef unionDef = (UnionDef) firstQuery;
        return (QueryDef) unionDef.union(secondQuery);
    }
}
