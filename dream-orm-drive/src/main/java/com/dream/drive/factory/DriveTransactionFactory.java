package com.dream.drive.factory;

import com.dream.drive.transaction.DriveTransaction;
import com.dream.system.transaction.Transaction;
import com.dream.system.transaction.factory.TransactionFactory;

import javax.sql.DataSource;

/**
 * 驱动事务工厂。
 * 创建通过 TransManager 加入当前线程事务上下文的 {@link DriveTransaction}；不提供跨数据源全局事务。
 */
public class DriveTransactionFactory implements TransactionFactory {
    @Override
    public Transaction getTransaction(DataSource dataSource) {
        return new DriveTransaction(dataSource);
    }
}
