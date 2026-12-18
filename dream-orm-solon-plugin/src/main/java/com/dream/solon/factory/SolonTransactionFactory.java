package com.dream.solon.factory;

import com.dream.solon.transaction.SolonTransaction;
import com.dream.system.transaction.Transaction;
import com.dream.system.transaction.factory.TransactionFactory;

import javax.sql.DataSource;

/**
 * Solon 事务适配工厂。
 * 为每个 DataSource 创建通过 Solon TranUtils 获取和释放连接的 {@link SolonTransaction}。
 */
public class SolonTransactionFactory implements TransactionFactory {
    @Override
    public Transaction getTransaction(DataSource dataSource) {
        return new SolonTransaction(dataSource);
    }
}
