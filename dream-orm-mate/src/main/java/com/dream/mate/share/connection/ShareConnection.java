package com.dream.mate.share.connection;

import com.dream.mate.share.datasource.ShareDataSource;
import com.dream.mate.share.holder.DataSourceHolder;
import com.dream.util.common.ObjectUtil;

import java.sql.Connection;
import java.sql.DatabaseMetaData;
import java.sql.SQLException;
import java.util.*;

/**
 * 跨数据源共享事务的连接外观。
 * 根据当前线程绑定的数据源名称懒加载对应物理连接，并统一维护初始化参数、提交、回滚和关闭顺序。
 * 同一事务内可以访问多个数据源，物理连接则在事务结束时逆序释放。
 */
public class ShareConnection extends AbstractConnection {
    private Map<String, Connection> connectionMap = new LinkedHashMap<>();
    private List<Initialization> initializationList = new ArrayList<>(4);
    private ShareDataSource shareDataSource;
    private boolean autoCommit = true;
    private boolean close = false;
    private boolean readOnly = false;
    private int level;

    public ShareConnection(ShareDataSource shareDataSource) {
        this.shareDataSource = shareDataSource;
    }

    @Override
    protected Connection getConnection() throws SQLException {
        if (close) {
            throw new SQLException("连接已关闭");
        }
        String dataSourceName = getDataSourceName();
        Connection connection = connectionMap.get(dataSourceName);
        if (connection == null) {
            connection = shareDataSource.getConnection(dataSourceName);
            if (!ObjectUtil.isNull(initializationList)) {
                for (Initialization initialization : initializationList) {
                    initialization.doInit(connection);
                }
            }
            connectionMap.put(dataSourceName, connection);
        }
        return connection;
    }

    @Override
    public void commit() throws SQLException {
        Collection<Connection> connections = connectionMap.values();
        Connection[] connectionArray = connections.toArray(new Connection[0]);
        for (int i = connectionArray.length - 1; i >= 0; i--) {
            connectionArray[i].commit();
        }
    }

    @Override
    public void rollback() throws SQLException {
        Collection<Connection> connections = connectionMap.values();
        Connection[] connectionArray = connections.toArray(new Connection[0]);
        for (int i = connectionArray.length - 1; i >= 0; i--) {
            connectionArray[i].rollback();
        }
    }

    @Override
    public void close() throws SQLException {
        Collection<Connection> connections = connectionMap.values();
        Connection[] connectionArray = connections.toArray(new Connection[0]);
        for (int i = connectionArray.length - 1; i >= 0; i--) {
            connectionArray[i].close();
        }
        connectionMap.clear();
        close = true;
    }

    @Override
    public boolean isClosed() throws SQLException {
        return close;
    }

    @Override
    public DatabaseMetaData getMetaData() throws SQLException {
        return getConnection().getMetaData();
    }

    @Override
    public boolean isReadOnly() throws SQLException {
        return readOnly;
    }

    @Override
    public void setReadOnly(boolean readOnly) throws SQLException {
        addInitialization(connection -> connection.setReadOnly(readOnly));
        this.readOnly = readOnly;
    }

    @Override
    public boolean getAutoCommit() throws SQLException {
        return autoCommit;
    }

    @Override
    public void setAutoCommit(boolean autoCommit) throws SQLException {
        addInitialization(connection -> connection.setAutoCommit(autoCommit));
        this.autoCommit = autoCommit;
    }

    @Override
    public int getTransactionIsolation() throws SQLException {
        return level;
    }

    @Override
    public void setTransactionIsolation(int level) throws SQLException {
        addInitialization(
                connection -> connection.setTransactionIsolation(level)
        );
        this.level = level;
    }

    private void addInitialization(
            Initialization initialization
    ) throws SQLException {
        initializationList.add(initialization);
        for (Connection connection : connectionMap.values()) {
            initialization.doInit(connection);
        }
    }

    protected String getDataSourceName() {
        String dataSourceName = DataSourceHolder.get();
        if (dataSourceName == null) {
            dataSourceName = shareDataSource.getPrimary();
        }
        return dataSourceName;
    }

    interface Initialization {
        void doInit(Connection connection) throws SQLException;
    }
}
