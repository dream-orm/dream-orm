package com.dream.system.transaction.factory;

import com.dream.system.transaction.JdbcTransaction;
import com.dream.system.transaction.Transaction;

import javax.sql.DataSource;

/**
 * JDBC 事务工厂。
 * 为每次 Session 创建绑定指定 DataSource 的独立 {@link JdbcTransaction}，本身不参与线程事务传播。
 */
public class JdbcTransactionFactory implements TransactionFactory {
    @Override
    public Transaction getTransaction(DataSource dataSource) {
        return new JdbcTransaction(dataSource);
    }
}
