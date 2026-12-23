package com.dream.tests.integration;

import com.dream.drive.factory.DefaultDriveFactory;
import com.dream.flex.def.DeleteDef;
import com.dream.flex.def.FunctionDef;
import com.dream.flex.def.InsertDef;
import com.dream.flex.def.QueryDef;
import com.dream.flex.def.UpdateDef;
import com.dream.flex.def.defaults.DefaultQueryDef;
import com.dream.flex.factory.DefaultFlexQueryFactory;
import com.dream.flex.mapper.FlexMapper;
import com.dream.system.config.Page;
import com.dream.template.mapper.TemplateMapper;
import com.dream.tests.fixtures.db.Account;
import com.dream.tests.fixtures.db.AccountMapper;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.sql.Connection;
import java.sql.Statement;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link FlexMapper} 全部公开数据库执行方法的 H2 集成测试。
 */
class H2FlexMapperOperationTest {
    private FlexMapper flexMapper;
    private TemplateMapper templateMapper;

    @BeforeEach
    void createDatabase() throws Exception {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:flex_operation_"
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
        flexMapper = drive.flexMapper();
        templateMapper = drive.templateMapper();
    }

    @Test
    void selectOneSelectListSelectPageAndExistsExecuteRealQueries() {
        templateMapper.batchInsert(Arrays.asList(
                new Account("Alice", 20),
                new Account("Bob", 30),
                new Account("Carol", 40)
        ));

        Account bob = flexMapper.selectOne(accountByName("Bob"), Account.class);
        assertEquals(Integer.valueOf(30), bob.getAge());
        assertNull(flexMapper.selectOne(accountByName("Nobody"), Account.class));

        List<Integer> ages = flexMapper.selectList(ageQuery(), Integer.class);
        assertEquals(Arrays.asList(20, 30, 40), ages);
        List<Account> adults = flexMapper.selectList(accountsAboveAge(20), Account.class);
        assertEquals(
                Arrays.asList("Bob", "Carol"),
                Arrays.asList(adults.get(0).getName(), adults.get(1).getName())
        );

        Page<Account> page = flexMapper.selectPage(
                allAccountsByAge(),
                Account.class,
                new Page<Account>(2, 2)
        );
        assertEquals(3L, page.getTotal());
        assertEquals(1, page.getRows().size());
        assertEquals("Carol", page.getRows().iterator().next().getName());

        QueryDef bobQuery = accountByName("Bob");
        assertTrue(flexMapper.exists(bobQuery));
        assertFalse(flexMapper.exists(accountByName("Nobody")));
        assertEquals("Bob", flexMapper.selectOne(bobQuery, Account.class).getName());
    }

    @Test
    void insertUpdateDeleteAndEveryBatchExecuteOverloadChangeDatabaseRows() {
        assertEquals(1, flexMapper.execute(insertAccount("Alice", 20)));

        List<int[]> defaultInsertResult = flexMapper.execute(new InsertDef[]{
                insertAccount("Bob", 30),
                insertAccount("Carol", 40)
        });
        assertEquals(1, defaultInsertResult.size());
        assertEquals(2, defaultInsertResult.get(0).length);

        List<int[]> sizedInsertResult = flexMapper.execute(new InsertDef[]{
                insertAccount("Dave", 50)
        }, 1);
        assertEquals(1, sizedInsertResult.size());
        assertEquals(1, sizedInsertResult.get(0).length);
        assertEquals(Integer.valueOf(4), templateMapper.selectCount(Account.class, new Object()));

        assertEquals(1, flexMapper.execute(
                updateAccount("Alice", 21)
        ));
        assertEquals(Integer.valueOf(21), flexMapper.selectOne(
                accountByName("Alice"),
                Account.class
        ).getAge());

        List<int[]> defaultUpdateResult = flexMapper.execute(new UpdateDef[]{
                updateAccount("Bob", 31),
                updateAccount("Carol", 41)
        });
        assertEquals(1, defaultUpdateResult.size());
        assertEquals(2, defaultUpdateResult.get(0).length);
        assertEquals(Integer.valueOf(31),
                flexMapper.selectOne(accountByName("Bob"), Account.class).getAge());
        assertEquals(Integer.valueOf(41),
                flexMapper.selectOne(accountByName("Carol"), Account.class).getAge());

        List<int[]> sizedUpdateResult = flexMapper.execute(new UpdateDef[]{
                updateAccount("Dave", 51)
        }, 1);
        assertEquals(1, sizedUpdateResult.size());
        assertEquals(1, sizedUpdateResult.get(0).length);
        assertEquals(Integer.valueOf(51),
                flexMapper.selectOne(accountByName("Dave"), Account.class).getAge());

        assertEquals(1, flexMapper.execute(deleteAccount("Dave")));
        assertEquals(0, flexMapper.execute(deleteAccount("Dave")));
        assertFalse(flexMapper.exists(accountByName("Dave")));

        assertEquals(0, flexMapper.execute(updateAccount("Nobody", 99)));
        assertEquals(2, flexMapper.execute(
                FunctionDef.delete("account")
                        .where(FunctionDef.col("age").geq(31))
        ));
        assertEquals(Integer.valueOf(1), templateMapper.selectCount(Account.class, new Object()));
        assertEquals(1, flexMapper.selectList(accountByName("Alice"), Account.class).size());

        assertNull(flexMapper.execute((InsertDef[]) null));
        assertNull(flexMapper.execute((UpdateDef[]) null));
    }

    private QueryDef accountByName(String name) {
        DefaultQueryDef query = new DefaultQueryDef(new DefaultFlexQueryFactory());
        return (QueryDef) query.select(
                        FunctionDef.col("id"),
                        FunctionDef.col("name"),
                        FunctionDef.col("age")
                )
                .from("account")
                .where(FunctionDef.col("name").eq(name));
    }

    private QueryDef ageQuery() {
        DefaultQueryDef query = new DefaultQueryDef(new DefaultFlexQueryFactory());
        return (QueryDef) query.select(FunctionDef.col("age"))
                .from("account")
                .orderBy(FunctionDef.col("age").asc());
    }

    private QueryDef accountsAboveAge(int age) {
        DefaultQueryDef query = new DefaultQueryDef(new DefaultFlexQueryFactory());
        return (QueryDef) query.select(
                        FunctionDef.col("id"),
                        FunctionDef.col("name"),
                        FunctionDef.col("age")
                )
                .from("account")
                .where(FunctionDef.col("age").gt(age))
                .orderBy(FunctionDef.col("age").asc());
    }

    private QueryDef allAccountsByAge() {
        DefaultQueryDef query = new DefaultQueryDef(new DefaultFlexQueryFactory());
        return (QueryDef) query.select(
                        FunctionDef.col("id"),
                        FunctionDef.col("name"),
                        FunctionDef.col("age")
                )
                .from("account")
                .orderBy(FunctionDef.col("age").asc());
    }

    private InsertDef insertAccount(String name, int age) {
        return FunctionDef.insertInto("account")
                .columns(FunctionDef.col("name"), FunctionDef.col("age"))
                .values(name, age);
    }

    private UpdateDef updateAccount(String name, int age) {
        return FunctionDef.update("account")
                .set(FunctionDef.col("age"), age)
                .where(FunctionDef.col("name").eq(name));
    }

    private DeleteDef deleteAccount(String name) {
        return FunctionDef.delete("account")
                .where(FunctionDef.col("name").eq(name));
    }
}
