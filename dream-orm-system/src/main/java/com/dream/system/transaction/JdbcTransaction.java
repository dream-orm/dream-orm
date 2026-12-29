package com.dream.system.transaction;


import com.dream.util.exception.DreamRunTimeException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * JDBC 事务实现。
 * 管理单个 DataSource 的物理连接：按设定切换自动提交，在手动提交模式下执行提交/回滚，并在关闭前恢复自动提交。
 */
public class JdbcTransaction implements Transaction {

    protected Connection connection;
    protected boolean autoCommit;
    private DataSource dataSource;

    public JdbcTransaction(DataSource dataSource) {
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
        try {
            if (connection != null && !connection.getAutoCommit()) {
                connection.commit();
            }
        } catch (SQLException e) {
            throw new DreamRunTimeException("提交事务失败", e);
        }
    }

    @Override
    public void rollback() {
        try {
            if (connection != null && !connection.getAutoCommit()) {
                connection.rollback();
            }
        } catch (SQLException e) {
            throw new DreamRunTimeException("回滚事务失败", e);
        }
    }

    @Override
    public void close() {
        try {
            if (connection != null && !connection.isClosed()) {
                resetAutoCommit();
                connection.close();
            }
        } catch (SQLException e) {
            throw new DreamRunTimeException("关闭连接失败", e);
        }
    }

    @Override
    public boolean isAutoCommit() {
        return autoCommit;
    }

    @Override
    public void setAutoCommit(boolean autoCommit) {
        this.autoCommit = autoCommit;
    }

    protected void setDesiredAutoCommit(boolean desiredAutoCommit) throws SQLException {
        if (connection.getAutoCommit() != desiredAutoCommit) {
            connection.setAutoCommit(desiredAutoCommit);
        }
    }

    protected void resetAutoCommit() throws SQLException {
        if (!connection.getAutoCommit()) {
            connection.setAutoCommit(true);
        }
    }

    protected void openConnection() throws SQLException {
        connection = dataSource.getConnection();
        setDesiredAutoCommit(autoCommit);
    }
}
