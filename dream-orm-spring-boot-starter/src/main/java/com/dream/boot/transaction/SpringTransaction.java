package com.dream.boot.transaction;

import com.dream.system.transaction.Transaction;
import com.dream.util.exception.DreamRunTimeException;
import org.springframework.jdbc.datasource.DataSourceUtils;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;

/**
 * Spring JDBC 连接管理适配的事务实现。
 * 通过 DataSourceUtils 加入已有 Spring 事务；仅在连接不受 Spring 事务托管且非自动提交时自行提交或回滚，
 * 关闭时只把连接归还给 Spring 数据源资源管理器。
 */
public class SpringTransaction implements Transaction {

    private DataSource dataSource;
    private Connection connection;
    private boolean isConnectionTransactional;
    private boolean autoCommit;

    public SpringTransaction(DataSource dataSource) {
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
        DataSourceUtils.releaseConnection(this.connection, this.dataSource);
    }

    @Override
    public boolean isAutoCommit() {
        return autoCommit;
    }

    @Override
    public void setAutoCommit(boolean autoCommit) {

    }

    protected void openConnection() throws SQLException {
        this.connection = DataSourceUtils.getConnection(this.dataSource);
        this.autoCommit = this.connection.getAutoCommit();
        this.isConnectionTransactional = DataSourceUtils.isConnectionTransactional(this.connection, this.dataSource);
    }
}
