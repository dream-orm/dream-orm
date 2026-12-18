package com.dream.boot.factory;

import com.dream.boot.transaction.SpringTransaction;
import com.dream.system.transaction.Transaction;
import com.dream.system.transaction.factory.TransactionFactory;

import javax.sql.DataSource;

/**
 * Spring 事务适配工厂。
 * 为每个 DataSource 创建使用 Spring DataSourceUtils 获取和释放连接的 {@link SpringTransaction}。
 */
public class SpringTransactionFactory implements TransactionFactory {
    @Override
    public Transaction getTransaction(DataSource dataSource) {
        return new SpringTransaction(dataSource);
    }
}
