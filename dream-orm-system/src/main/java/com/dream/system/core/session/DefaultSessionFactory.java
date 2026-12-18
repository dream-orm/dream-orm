package com.dream.system.core.session;

import com.dream.system.cache.Cache;
import com.dream.system.cache.CacheFactory;
import com.dream.system.config.Configuration;
import com.dream.system.core.executor.*;
import com.dream.system.datasource.DataSourceFactory;
import com.dream.system.transaction.Transaction;

import javax.sql.DataSource;


/**
 * 默认 Session 工厂。
 * 根据共享 Configuration 创建独立的 Mapper 缓存、执行器链和事务边界。
 */
public class DefaultSessionFactory implements SessionFactory {
    protected Configuration configuration;
    protected DataSource dataSource;
    protected boolean sessionCache;
    protected Cache cache;

    public DefaultSessionFactory(Configuration configuration) {
        this.configuration = configuration;
        DataSourceFactory dataSourceFactory = configuration.getDataSourceFactory();
        dataSource = dataSourceFactory.getDataSource();
        CacheFactory cacheFactory = configuration.getCacheFactory();
        sessionCache = cacheFactory.isSessionCache();
        cache = cacheFactory.getCache();
    }

    @Override
    public Session openSession(boolean autoCommit) {
        Transaction transaction = configuration.getTransactionFactory().getTransaction(dataSource);
        transaction.setAutoCommit(autoCommit);
        Executor executor = new JdbcExecutor(transaction, configuration.getStatementHandler(), configuration.getResultSetHandler());
        if (sessionCache) {
            executor = new SessionCacheExecutor(executor);
        }
        if (this.cache != null) {
            executor = new CacheExecutor(executor, this.cache);
        }
        executor = new ListenerExecutor(executor, configuration.getListenerFactory());
        executor = new ActionExecutor(executor);
        return openSession(executor);
    }

    @Override
    public Session openSession(Executor executor) {
        return new DefaultSession(configuration, executor);
    }

    @Override
    public Configuration getConfiguration() {
        return configuration;
    }
}
