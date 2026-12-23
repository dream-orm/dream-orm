package com.dream.system.core.executor;

import com.dream.system.config.Command;
import com.dream.system.config.MappedStatement;
import com.dream.system.core.resultsethandler.ResultSetHandler;
import com.dream.system.core.session.Session;
import com.dream.system.core.statementhandler.StatementHandler;
import com.dream.system.transaction.Transaction;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.util.exception.DreamRunTimeException;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.sql.Types;

/**
 * JDBC 执行器。
 * 根据 SQL 命令选择查询、更新、自增主键读取或批量执行，并负责语句和结果集关闭。
 */
public class JdbcExecutor implements Executor {
    protected Transaction transaction;
    protected StatementHandler statementHandler;
    protected ResultSetHandler resultSetHandler;


    public JdbcExecutor(Transaction transaction, StatementHandler statementHandler, ResultSetHandler resultSetHandler) {
        this.transaction = transaction;
        this.statementHandler = statementHandler;
        this.resultSetHandler = resultSetHandler;
    }

    @Override
    public Object execute(MappedStatement mappedStatement, Session session) throws SQLException {
        try (Statement statement = statementHandler(mappedStatement).prepare(transaction.getConnection(), mappedStatement)) {
            Command command = mappedStatement.getCommand();
            switch (command) {
                case QUERY:
                    return query(statement, mappedStatement, session);
                case UPDATE:
                case DELETE:
                case CREATE:
                case ALTER:
                case RENAME:
                case TRUNCATE:
                case DROP:
                    return update(statement, mappedStatement, session);
                case INSERT:
                    return insert(statement, mappedStatement, session);
                case BATCH:
                    return batch(statement, mappedStatement, session);
                default:
                    return executeNone(statement, mappedStatement, session);
            }
        }
    }

    protected Object query(Statement statement, MappedStatement mappedStatement, Session session) throws SQLException {
        try (ResultSet resultSet = statementHandler(mappedStatement).query(statement, mappedStatement)) {
            return resultSetHandler(mappedStatement).result(resultSet, mappedStatement);
        }
    }

    protected Object update(Statement statement, MappedStatement mappedStatement, Session session) throws SQLException {
        Object result = statementHandler(mappedStatement).update(statement, mappedStatement);
        return result;
    }

    protected Object insert(Statement statement, MappedStatement mappedStatement, Session session) throws SQLException {
        Object result = statementHandler(mappedStatement).update(statement, mappedStatement);
        String[] columnNames = mappedStatement.getColumnNames();
        if (columnNames != null && columnNames.length > 0) {
            Object[] results = new Object[columnNames.length];
            TypeHandler[] columnTypeHandlers = mappedStatement.getColumnTypeHandlers();
            try (ResultSet generatedKeys = statement.getGeneratedKeys()) {
                if (generatedKeys != null && generatedKeys.next()) {
                    for (int i = 0; i < columnNames.length; i++) {
                        results[i] = getGeneratedKey(
                                generatedKeys,
                                columnTypeHandlers[i],
                                columnNames[i],
                                i + 1
                        );
                    }
                    result = results;
                }
            }
        }
        return result;
    }

    protected Object getGeneratedKey(ResultSet generatedKeys,
                                     TypeHandler typeHandler,
                                     String columnName,
                                     int index) throws SQLException {
        try {
            return typeHandler.getResult(generatedKeys, columnName, Types.NULL);
        } catch (SQLException columnError) {
            // 部分驱动（如 SQLite）只能按序号读取生成键，不能可靠匹配请求列名。
            try {
                return typeHandler.getResult(generatedKeys, index, Types.NULL);
            } catch (SQLException indexError) {
                indexError.addSuppressed(columnError);
                throw indexError;
            }
        }
    }

    protected Object batch(Statement statement, MappedStatement mappedStatement, Session session) throws SQLException {
        Object result = statementHandler(mappedStatement).batch(statement, mappedStatement);
        return result;
    }

    protected Object execute(MappedStatement mappedStatement, Function<Statement, Object> function) throws SQLException {
        try (Statement statement = statementHandler(mappedStatement).prepare(transaction.getConnection(), mappedStatement)) {
            return function.apply(statement);
        }
    }

    protected Object executeNone(Statement statement, MappedStatement mappedStatement, Session session) {
        throw new DreamRunTimeException("SQL类型" + mappedStatement.getCommand() + "不支持");
    }

    protected StatementHandler statementHandler(MappedStatement mappedStatement) {
        StatementHandler statementHandler = mappedStatement.getStatementHandler();
        if (statementHandler == null) {
            return this.statementHandler;
        } else {
            return statementHandler;
        }
    }

    protected ResultSetHandler resultSetHandler(MappedStatement mappedStatement) {
        ResultSetHandler resultSetHandler = mappedStatement.getResultSetHandler();
        if (resultSetHandler == null) {
            return this.resultSetHandler;
        } else {
            return resultSetHandler;
        }
    }

    @Override
    public boolean isAutoCommit() {
        return transaction.isAutoCommit();
    }

    @Override
    public void commit() {
        transaction.commit();
    }

    @Override
    public void rollback() {
        transaction.rollback();
    }

    @Override
    public void close() {
        transaction.close();
    }
}
