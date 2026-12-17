package com.dream.tests.framework;

import com.dream.antlr.factory.DefaultMyFunctionFactory;
import com.dream.antlr.sql.ToMySQL;
import com.dream.antlr.sql.ToPostgreSQL;
import com.dream.drive.config.DreamProperties;
import com.dream.drive.listener.DebugListener;
import com.dream.flex.mapper.FlexMapper;
import com.dream.solon.factory.SolonTransactionFactory;
import com.dream.solon.plugin.DreamAutoConfiguration;
import com.dream.system.cache.Cache;
import com.dream.system.cache.MemoryCache;
import com.dream.system.config.Configuration;
import com.dream.system.core.session.SessionFactory;
import com.dream.system.datasource.DataSourceFactory;
import com.dream.system.inject.ActionInject;
import com.dream.system.inject.factory.DefaultInjectFactory;
import com.dream.system.plugin.interceptor.Interceptor;
import com.dream.system.plugin.invocation.Invocation;
import com.dream.template.mapper.TemplateMapper;
import com.dream.template.sequence.AutoIncrementSequence;
import com.dream.template.session.SessionTemplate;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.Method;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class SolonAutoConfigurationTest {

    @Test
    void defaultConfigurationBuildsTheCompleteSolonStack() throws Exception {
        DreamAutoConfiguration auto = auto(new DreamProperties());
        Cache noneCache = auto.cache();

        assertNotNull(auto.statementHandler());
        assertNotNull(auto.resultSetHandler());
        assertNotNull(auto.sessionFactoryBuilder());
        assertInstanceOf(ToMySQL.class, auto.toSQL());
        assertNotNull(auto.interceptors());
        assertNotNull(auto.myFunctionFactory());
        assertNotNull(auto.compileFactory(auto.myFunctionFactory()));
        assertNotNull(auto.injects());
        assertInstanceOf(DefaultInjectFactory.class, auto.injectFactory(auto.injects()));
        assertNotNull(auto.invokerFactory());
        assertNotNull(auto.dialectFactory(auto.toSQL()));
        assertNull(auto.cacheFactory(noneCache).getCache());
        assertNotNull(auto.typeHandlerFactory());
        assertNotNull(auto.listeners());
        assertNull(auto.listenerFactory(auto.listeners()).getListeners());
        assertInstanceOf(SolonTransactionFactory.class, auto.transactionFactory());

        JdbcDataSource dataSource = dataSource();
        DataSourceFactory dataSourceFactory = auto.dataSourceFactory(dataSource);
        assertSame(dataSource, dataSourceFactory.getDataSource());

        Configuration configuration = new Configuration();
        SessionFactory sessionFactory = auto.sessionFactory(
                configuration,
                auto.pluginFactory(),
                auto.invokerFactory(),
                auto.dialectFactory(auto.toSQL()),
                auto.cacheFactory(noneCache),
                auto.typeHandlerFactory(),
                auto.compileFactory(auto.myFunctionFactory()),
                auto.injectFactory(auto.injects()),
                auto.listenerFactory(),
                dataSourceFactory,
                auto.transactionFactory(),
                auto.statementHandler(),
                auto.resultSetHandler(),
                auto.sessionFactoryBuilder()
        );
        SessionTemplate sessionTemplate = auto.sessionTemplate(
                auto.sessionHolder(sessionFactory),
                sessionFactory
        );
        TemplateMapper templateMapper = auto.templateMapper(
                sessionTemplate,
                auto.sequence()
        );
        FlexMapper flexMapper = auto.flexMapper(sessionTemplate);

        assertInstanceOf(AutoIncrementSequence.class, auto.sequence());
        assertSame(configuration, sessionTemplate.getConfiguration());
        assertNotNull(templateMapper);
        assertNotNull(flexMapper);
    }

    @Test
    void configuredClassNamesDriveFactoriesAndNoneCacheRejectsOperations() throws Exception {
        DreamProperties properties = new DreamProperties();
        properties.setToSQL(ToPostgreSQL.class.getName());
        properties.setCache(MemoryCache.class.getName());
        properties.setMyFunctionFactory(DefaultMyFunctionFactory.class.getName());
        properties.setInterceptors(new String[]{NoopInterceptor.class.getName()});
        properties.setInjects(new String[]{ActionInject.class.getName()});
        properties.setListeners(new String[]{DebugListener.class.getName()});
        DreamAutoConfiguration auto = auto(properties);

        assertInstanceOf(ToPostgreSQL.class, auto.toSQL());
        assertInstanceOf(DefaultMyFunctionFactory.class, auto.myFunctionFactory());
        assertNotNull(auto.pluginFactory(new NoopInterceptor()));
        assertNotNull(auto.injectFactory(new ActionInject()));
        assertTrue(auto.listenerFactory(new DebugListener()).getListeners().length >= 1);
        assertInstanceOf(MemoryCache.class, auto.cacheFactory(auto.cache()).getCache());

        Cache noneCache = auto.cache();
        UnsupportedOperationException exception = assertThrows(
                UnsupportedOperationException.class,
                noneCache::clear
        );
        assertTrue(exception.getMessage().contains("不支持的缓存操作"));
    }

    private DreamAutoConfiguration auto(DreamProperties properties) throws Exception {
        DreamAutoConfiguration auto = new DreamAutoConfiguration();
        Field field = DreamAutoConfiguration.class.getDeclaredField("dreamProperties");
        field.setAccessible(true);
        field.set(auto, properties);
        return auto;
    }

    private JdbcDataSource dataSource() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:solon_config;DB_CLOSE_DELAY=-1");
        dataSource.setUser("sa");
        return dataSource;
    }

    public static class NoopInterceptor implements Interceptor {
        @Override
        public Object interceptor(Invocation invocation) throws Throwable {
            return invocation.proceed();
        }

        @Override
        public java.util.Set<Method> methods() {
            return Collections.emptySet();
        }
    }
}
