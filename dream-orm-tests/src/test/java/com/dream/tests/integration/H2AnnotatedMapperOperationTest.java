package com.dream.tests.integration;

import com.dream.drive.factory.DefaultDriveFactory;
import com.dream.system.config.Page;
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
import java.util.Map;
import java.util.UUID;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 注解式 Mapper 代理的查询、分页和增删改数据库操作测试。
 */
class H2AnnotatedMapperOperationTest {
    private AccountMapper mapper;

    @BeforeEach
    void createDatabase() throws Exception {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:mapper_operation_"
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
        mapper = drive.session().getMapper(AccountMapper.class);
    }

    @Test
    void annotatedMapperExecutesEveryQueryAndMutationShape() {
        assertEquals(1, mapper.insertAccount("Alice", 20));
        assertEquals(1, mapper.insertAccount("Bob", 30));
        assertEquals(1, mapper.insertAccount("Carol", 40));
        assertEquals(1, mapper.insertAccount("Dave", 50));
        assertEquals(Long.valueOf(4L), mapper.countAll());

        List<Account> alices = mapper.selectByName("Alice");
        assertEquals(1, alices.size());
        Account alice = alices.get(0);
        assertEquals("Alice", mapper.selectNameById(alice.getId()));
        Account selected = mapper.selectById(alice.getId());
        assertEquals(Integer.valueOf(20), selected.getAge());
        assertNull(mapper.selectById(Long.MAX_VALUE));
        assertNull(mapper.selectNameById(Long.MAX_VALUE));
        assertTrue(mapper.selectByName("Nobody").isEmpty());

        List<Map> rows = mapper.selectRows();
        assertEquals(4, rows.size());
        Map dave = rows.get(3);
        assertEquals("Dave", columnValue(dave, "NAME", "name"));
        assertEquals(Integer.valueOf(50), columnValue(dave, "AGE", "age"));

        Page page = new Page(2, 2);
        List<Account> pageRows = mapper.selectPage(page);
        assertEquals(4L, page.getTotal());
        assertEquals(2, pageRows.size());
        assertEquals(
                Arrays.asList("Carol", "Dave"),
                Arrays.asList(pageRows.get(0).getName(), pageRows.get(1).getName())
        );

        assertEquals(1, mapper.updateAccount(alice.getId(), "Alice Updated", 21));
        assertEquals("Alice Updated", mapper.selectNameById(alice.getId()));
        assertEquals(Integer.valueOf(21), mapper.selectById(alice.getId()).getAge());

        assertEquals(1, mapper.rename("Bob", "Robert"));
        assertEquals(1, mapper.selectByName("Robert").size());
        assertTrue(mapper.selectByName("Bob").isEmpty());

        assertEquals(1, mapper.deleteAccount(alice.getId()));
        assertEquals(0, mapper.deleteAccount(alice.getId()));
        assertNull(mapper.selectById(alice.getId()));
        assertEquals(Long.valueOf(3L), mapper.countAll());
    }

    private Object columnValue(Map row, String upperName, String lowerName) {
        return row.containsKey(upperName) ? row.get(upperName) : row.get(lowerName);
    }
}
