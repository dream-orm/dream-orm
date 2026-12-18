package com.dream.drive.transaction;

import com.dream.system.transaction.Transaction;
import com.dream.util.exception.DreamRunTimeException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * 驱动事务实现。
 * 从 TransManager 获取当前传播上下文对应的连接；仅对未受管理器托管且非自动提交的连接执行提交、回滚和关闭。
 */
public class DriveTransaction implements Transaction {

    private DataSource dataSource;
    private Connection connection;
    private boolean isConnectionTransactional;
    private boolean autoCommit;
    private boolean autoCommitConfigured;

    public DriveTransaction(DataSource dataSource) {
        this.dataSource = dataSource;
    }

    @Override
    public Connection getConnection() throws SQLException {
        if (connection == null) {
            openConnection();
        }
        return connection;
    }

    @Override
    public void commit() {
        if (this.connection != null && !this.isConnectionTransactional && !this.autoCommit) {
            try {
                this.connection.commit();
            } catch (SQLException e) {
                throw new DreamRunTimeException("提交事务失败", e);
            }
        }
    }

    @Override
    public void rollback() {
        if (this.connection != null && !this.isConnectionTransactional && !this.autoCommit) {
            try {
                this.connection.rollback();
            } catch (SQLException e) {
                throw new DreamRunTimeException("回滚事务失败", e);
            }
        }
    }

    @Override
    public void close() {
        if (connection != null && !isConnectionTransactional) {
            try {
                connection.close();
            } catch (SQLException e) {
                throw new DreamRunTimeException("关闭连接失败", e);
            }
        }
    }

    @Override
    public boolean isAutoCommit() {
        return autoCommit;
    }

    @Override
    public void setAutoCommit(boolean autoCommit) {
        this.autoCommit = autoCommit;
        this.autoCommitConfigured = true;
        if (connection != null && !isConnectionTransactional) {
            try {
                if (connection.getAutoCommit() != autoCommit) {
                    connection.setAutoCommit(autoCommit);
                }
            } catch (SQLException e) {
                throw new DreamRunTimeException(
                        "设置事务自动提交失败",
                        e
                );
            }
        }
    }

    protected void openConnection() throws SQLException {
        this.connection = TransManager.getConnection(dataSource);
        this.isConnectionTransactional = TransManager.isTrans();
        if (!isConnectionTransactional
                && autoCommitConfigured
                && connection.getAutoCommit() != autoCommit) {
            connection.setAutoCommit(autoCommit);
        }
        this.autoCommit = connection.getAutoCommit();
    }
}
