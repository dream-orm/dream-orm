package com.dream.drive.transaction;

import com.dream.util.exception.DreamRunTimeException;

import javax.sql.DataSource;
import java.sql.Connection;
import java.sql.SQLException;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Supplier;

/**
 * 编程式事务管理器与传播实现。
 * 通过 {@code Supplier} 执行事务，按 REQUIRED、REQUIRES_NEW、SUPPORTS、MANDATORY、NOT_SUPPORTED、NEVER 等策略创建或加入事务，
 * 并维护同一线程内事务标识到物理连接的映射。
 */
public class TransManager {
    private static final ThreadLocal<Map<String, Connection>> CONNECTION_HOLDER =
            ThreadLocal.withInitial(HashMap::new);
    private static final String TRANSACTION_PREFIX =
            Long.toUnsignedString(System.nanoTime(), 36) + "-";
    private static final AtomicLong TRANSACTION_SEQUENCE =
            new AtomicLong();

    private TransManager() {
    }

    /**
     * 执行事务
     *
     * @param supplier 自定义内容
     * @param <T>
     * @return 数据
     */
    public static <T> T exec(Supplier<T> supplier) {
        return exec(supplier, Propagation.REQUIRED);
    }

    /**
     * 执行事务
     *
     * @param supplier    自定义内容
     * @param propagation 事务传播机制
     * @param <T>
     * @return 数据
     */
    public static <T> T exec(Supplier<T> supplier, Propagation propagation) {
        String currentXID = TransactionContext.getXID();
        try {
            switch (propagation) {
                //若存在当前事务，则加入当前事务，若不存在当前事务，则创建新的事务
                case REQUIRED:
                    if (currentXID != null) {
                        return supplier.get();
                    } else {
                        return execNewTransactional(supplier);
                    }
                    //若存在当前事务，则加入当前事务，若不存在当前事务，则已非事务的方式运行
                case SUPPORTS:
                    return supplier.get();
                //若存在当前事务，则加入当前事务，若不存在当前事务，则已非事务的方式运行
                case MANDATORY:
                    if (currentXID != null) {
                        return supplier.get();
                    } else {
                        throw new DreamRunTimeException("未找到标记为'MANDATORY'传播的现有事务");
                    }
                    //始终以新事务的方式运行，若存在当前事务，则暂停（挂起）当前事务。
                case REQUIRES_NEW:
                    return execNewTransactional(supplier);
                //以非事务的方式运行，若存在当前事务，则暂停（挂起）当前事务。
                case NOT_SUPPORTED:
                    if (currentXID != null) {
                        TransactionContext.release();
                    }
                    return supplier.get();
                //以非事务的方式运行，若存在当前事务，则抛出异常。
                case NEVER:
                    if (currentXID != null) {
                        throw new DreamRunTimeException("标记为'NEVER'的事务找到现有事务");
                    }
                    return supplier.get();
                case NESTED:
                    //暂时不支持这种事务传递方式
                    //default 为 nested 方式
                default:
                    throw new DreamRunTimeException("事务管理器不允许嵌套事务");
            }
        } catch (SQLException e) {
            throw DreamRunTimeException.of("执行事务失败", e);
        } finally {
            //恢复上一级事务
            if (currentXID != null) {
                TransactionContext.holdXID(currentXID);
            }
        }
    }

    static <T> T execNewTransactional(Supplier<T> supplier) throws SQLException {
        String xid = startTransactional();
        try {
            T result = supplier.get();
            commit(xid);
            return result;
        } catch (Throwable e) {
            rollbackAfterFailure(xid, e);
            throw DreamRunTimeException.of("执行事务" + xid + "失败，已回滚", e);
        }
    }

    private static void rollbackAfterFailure(
            String xid,
            Throwable cause
    ) {
        try {
            rollback(xid);
        } catch (Throwable rollbackError) {
            cause.addSuppressed(rollbackError);
        }
    }

    static Connection getConnection(DataSource dataSource) throws SQLException {
        String xid = TransactionContext.getXID();
        if (xid != null) {
            Connection connection = getConnection(xid);
            if (connection == null) {
                connection = dataSource.getConnection();
                try {
                    if (connection.getAutoCommit()) {
                        connection.setAutoCommit(false);
                    }
                    CONNECTION_HOLDER.get().put(xid, connection);
                } catch (SQLException e) {
                    try {
                        connection.close();
                    } catch (SQLException closeException) {
                        e.addSuppressed(closeException);
                    }
                    throw e;
                }
            }
            return connection;
        } else {
            return dataSource.getConnection();
        }
    }

    static Connection getConnection(String xid) {
        Connection connection = CONNECTION_HOLDER.get().get(xid);
        return connection;
    }

    static String startTransactional() {
        String xid = TRANSACTION_PREFIX
                + Long.toUnsignedString(
                TRANSACTION_SEQUENCE.incrementAndGet(),
                36
        );
        TransactionContext.holdXID(xid);
        return xid;
    }

    static void commit(String xid) throws SQLException {
        Connection connection = getConnection(xid);
        try {
            if (connection != null) {
                connection.commit();
            }
        } catch (SQLException e) {
            closeWithSuppressed(xid, connection, e);
            throw e;
        }
        closeAndClear(xid, connection);
    }

    static void rollback(String xid) throws SQLException {
        Connection connection = getConnection(xid);
        try {
            if (connection != null) {
                connection.rollback();
            }
        } catch (SQLException e) {
            closeWithSuppressed(xid, connection, e);
            throw e;
        }
        closeAndClear(xid, connection);
    }

    private static void closeWithSuppressed(String xid, Connection connection, SQLException origin) {
        try {
            closeAndClear(xid, connection);
        } catch (SQLException closeException) {
            origin.addSuppressed(closeException);
        }
    }

    /**
     * 只清理当前 xid 对应的连接，不能清空整个 ThreadLocal。
     * REQUIRES_NEW 内层事务提交后，外层事务的连接仍需要保留。
     */
    private static void closeAndClear(String xid, Connection connection) throws SQLException {
        try {
            if (connection != null) {
                connection.close();
            }
        } finally {
            Map<String, Connection> connectionMap = CONNECTION_HOLDER.get();
            connectionMap.remove(xid);
            if (connectionMap.isEmpty()) {
                CONNECTION_HOLDER.remove();
            }
            // 只有当前事务栈顶就是该 xid 时才释放，避免把外层事务也一起释放掉
            if (xid.equals(TransactionContext.getXID())) {
                TransactionContext.release();
            }
        }
    }

    public static boolean isTrans() {
        return TransactionContext.getXID() != null;
    }
}
