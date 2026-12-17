package com.dream.tests.framework.springboot;

import com.dream.boot.holder.SpringSessionHolder;
import com.dream.flex.def.*;
import com.dream.flex.def.defaults.DefaultQueryDef;
import com.dream.flex.factory.DefaultFlexQueryFactory;
import com.dream.flex.mapper.FlexMapper;
import com.dream.jdbc.mapper.JdbcMapper;
import com.dream.system.cache.MemoryCache;
import com.dream.system.config.Configuration;
import com.dream.system.core.listener.factory.ListenerFactory;
import com.dream.template.mapper.TemplateMapper;
import com.dream.template.sequence.Sequence;
import com.dream.template.session.SessionHolder;
import com.dream.template.session.SessionTemplate;
import com.dream.tests.fixtures.db.Account;
import com.dream.tests.fixtures.db.AccountMapper;
import com.dream.tests.fixtures.db.AccountQuery;
import com.zaxxer.hikari.HikariDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.SpringBootConfiguration;
import org.springframework.boot.autoconfigure.EnableAutoConfiguration;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.context.ApplicationContext;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.jdbc.Sql;
import org.springframework.transaction.PlatformTransactionManager;
import org.springframework.transaction.support.TransactionTemplate;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest(
        classes = SpringBootStarterSmokeTest.TestApplication.class,
        webEnvironment = SpringBootTest.WebEnvironment.NONE,
        properties = {
                "spring.datasource.master.jdbc-url=jdbc:h2:mem:dream_boot_smoke;MODE=MySQL;DB_CLOSE_DELAY=-1",
                "spring.datasource.master.driver-class-name=org.h2.Driver",
                "spring.datasource.master.username=sa",
                "spring.datasource.master.password=",
                "spring.main.banner-mode=off",
                "dream.cache=com.dream.system.cache.MemoryCache"
        }
)
@Sql("/spring-boot-smoke/schema.sql")
class SpringBootStarterSmokeTest {

    @Autowired
    private ApplicationContext applicationContext;

    @Autowired
    private Configuration configuration;

    @Autowired
    private SessionTemplate session;

    @Autowired
    private TemplateMapper templateMapper;

    @Autowired
    private FlexMapper flexMapper;

    @Autowired
    private AccountMapper accountMapper;

    @Autowired
    private JdbcMapper jdbcMapper;

    @Autowired
    private PlatformTransactionManager transactionManager;

    @Test
    void startsAutoConfigurationBindsPropertiesAndRegistersBeans() {
        assertNotNull(applicationContext);
        assertInstanceOf(SpringSessionHolder.class,
                applicationContext.getBean(SessionHolder.class));
        assertInstanceOf(HikariDataSource.class,
                applicationContext.getBean(javax.sql.DataSource.class));
        assertInstanceOf(DreamConfig.SmokeSequence.class,
                applicationContext.getBean(Sequence.class));
        ListenerFactory listenerFactory = applicationContext.getBean(ListenerFactory.class);
        assertTrue(listenerFactory.getListeners().length == 1);
        assertInstanceOf(DreamConfig.NoopListener.class,
                listenerFactory.getListeners()[0]);
        assertSame(configuration, session.getConfiguration());
        assertNotNull(configuration.getTableFactory().getTableInfo("account"));
        assertInstanceOf(MemoryCache.class, configuration.getCacheFactory().getCache());
        assertTrue(configuration.getMapperFactory().getMapperTypeList().contains(AccountMapper.class));
        assertSame(session, applicationContext.getBean(SessionTemplate.class));
        assertNotNull(templateMapper);
        assertNotNull(flexMapper);
        assertNotNull(accountMapper);
        assertNotNull(jdbcMapper);
    }

    @Test
    void registeredMapperTemplateAndFlexMapperShareTheSameDatabase() {
        Account input = new Account("Alice", 28);
        Object generatedId = templateMapper.insertFetchKey(input);

        assertTrue(generatedId instanceof Number);
        assertEquals(Long.valueOf(((Number) generatedId).longValue()), input.getId());

        List<Account> mapped = accountMapper.selectByName("Alice");
        assertEquals(1, mapped.size());
        assertEquals(Integer.valueOf(28), mapped.get(0).getAge());
        assertEquals(1, accountMapper.rename("Alice", "Alicia"));
        assertEquals(1, accountMapper.selectByName("Alicia").size());

        DefaultQueryDef query = new DefaultQueryDef(new DefaultFlexQueryFactory());
        FromDef from = query.select(
                FunctionDef.column("id"),
                FunctionDef.column("name"),
                FunctionDef.column("age")
        );
        WhereDef where = from.from("account");
        HavingDef having = where.where(FunctionDef.column("name").eq("Alicia"));
        LimitDef sorted = having.orderBy(FunctionDef.column("age").asc());
        QueryDef completed = sorted;

        List<Account> flexResult = flexMapper.selectList(completed, Account.class);
        assertEquals(1, flexResult.size());
        assertEquals("Alicia", flexResult.get(0).getName());
    }

    @Test
    void springTransactionsCommitAndRollBackDreamOrmWrites() {
        TransactionTemplate transaction = new TransactionTemplate(transactionManager);

        transaction.execute(status -> {
            templateMapper.insert(new Account("Committed", 31));
            return null;
        });
        assertEquals(Integer.valueOf(1),
                templateMapper.selectCount(Account.class, new AccountQuery()));

        transaction.execute(status -> {
            templateMapper.insert(new Account("Rolled back", 32));
            status.setRollbackOnly();
            return null;
        });
        assertEquals(Integer.valueOf(1),
                templateMapper.selectCount(Account.class, new AccountQuery()));
        assertTrue(accountMapper.selectByName("Rolled back").isEmpty());
        assertEquals(Integer.valueOf(1),
                jdbcMapper.queryForObject("select count(*) from account", Integer.class));
    }

    @SpringBootConfiguration
    @EnableAutoConfiguration
    @Import(DreamConfig.class)
    static class TestApplication {
    }
}
