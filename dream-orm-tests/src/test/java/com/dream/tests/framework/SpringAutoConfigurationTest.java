package com.dream.tests.framework;

import com.dream.antlr.factory.DefaultMyFunctionFactory;
import com.dream.antlr.sql.ToMySQL;
import com.dream.antlr.sql.ToPostgreSQL;
import com.dream.boot.autoconfigure.DreamAutoConfiguration;
import com.dream.boot.autoconfigure.DreamProperties;
import com.dream.boot.factory.SpringTransactionFactory;
import com.dream.drive.listener.DebugListener;
import com.dream.flex.mapper.FlexMapper;
import com.dream.system.cache.DefaultCacheFactory;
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

import java.lang.reflect.Method;
import java.util.Collections;

import static org.junit.jupiter.api.Assertions.*;

class SpringAutoConfigurationTest {

    @Test
    void defaultConfigurationBuildsCoreFactoriesAndTheFullSessionStack() {
        DreamAutoConfiguration auto = new DreamAutoConfiguration(new DreamProperties());

        assertNotNull(auto.statementHandler());
        assertNotNull(auto.resultSetHandler());
        assertNotNull(auto.sessionFactoryBuilder());
        assertInstanceOf(ToMySQL.class, auto.toSQL());
        assertInstanceOf(DefaultMyFunctionFactory.class, auto.myFunctionFactory());
        assertInstanceOf(DefaultInjectFactory.class, auto.injectFactory());
        assertNotNull(auto.invokerFactory());
        assertNotNull(auto.typeHandlerFactory());
        assertEquals(null, auto.cacheFactory(null).getCache());
        assertEquals(null, auto.listenerFactory().getListeners());
        assertInstanceOf(SpringTransactionFactory.class, auto.transactionFactory());

        JdbcDataSource dataSource = dataSource();
        DataSourceFactory dataSourceFactory = auto.dataSourceFactory(dataSource);
        assertSame(dataSource, dataSourceFactory.getDataSource());

        Configuration configuration = new Configuration();
        SessionFactory sessionFactory = auto.sessionFactory(
                configuration,
                auto.pluginFactory(),
                auto.invokerFactory(),
                auto.dialectFactory(auto.toSQL()),
                auto.cacheFactory(null),
                auto.typeHandlerFactory(),
                auto.compileFactory(auto.myFunctionFactory()),
                auto.injectFactory(),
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
        assertInstanceOf(Configuration.class, sessionTemplate.getConfiguration());
        assertSame(configuration, sessionTemplate.getConfiguration());
        assertNotNull(templateMapper);
        assertNotNull(flexMapper);
        assertSame(dataSource, configuration.getDataSourceFactory().getDataSource());
        assertNotNull(configuration.getStatementHandler());
        assertNotNull(configuration.getResultSetHandler());
    }

    @Test
    void configuredClassNamesAreInstantiatedAndMergedWithInjectedBeans() {
        DreamProperties properties = new DreamProperties();
        properties.setToSQL(ToPostgreSQL.class.getName());
        properties.setCache(MemoryCache.class.getName());
        properties.setMyFunctionFactory(DefaultMyFunctionFactory.class.getName());
        properties.setInterceptors(new String[]{NoopInterceptor.class.getName()});
        properties.setInjects(new String[]{ActionInject.class.getName()});
        properties.setListeners(new String[]{DebugListener.class.getName()});
        DreamAutoConfiguration auto = new DreamAutoConfiguration(properties);

        assertInstanceOf(ToPostgreSQL.class, auto.toSQL());
        assertInstanceOf(MemoryCache.class, auto.cacheFactory(null).getCache());
        assertInstanceOf(DefaultMyFunctionFactory.class, auto.myFunctionFactory());
        assertNotNull(auto.compileFactory(auto.myFunctionFactory()));
        assertNotNull(auto.pluginFactory(new NoopInterceptor()));
        assertNotNull(auto.injectFactory(new ActionInject()));
        assertTrue(auto.listenerFactory(new DebugListener()).getListeners().length >= 1);
        assertInstanceOf(DefaultCacheFactory.class, auto.cacheFactory(null));
    }

    private JdbcDataSource dataSource() {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:spring_config;DB_CLOSE_DELAY=-1");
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
