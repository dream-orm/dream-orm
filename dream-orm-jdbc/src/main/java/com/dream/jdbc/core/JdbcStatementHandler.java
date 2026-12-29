package com.dream.jdbc.core;

import com.dream.system.config.BatchMappedStatement;
import com.dream.system.config.MappedStatement;
import com.dream.system.core.statementhandler.StatementHandler;

import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 原生 JDBC 语句处理器。
 * 使用 StatementSetter 绑定参数，并直接执行 SQL、查询或批量语句。
 */
public class JdbcStatementHandler implements StatementHandler<PreparedStatement> {
    private StatementSetter statementSetter;

    public JdbcStatementHandler(StatementSetter statementSetter) {
        this.statementSetter = statementSetter;
    }

    @Override
    public ResultSet query(PreparedStatement statement, MappedStatement mappedStatement) throws SQLException {
        statementSetter.setter(statement, mappedStatement);
        ResultSet resultSet = statement.executeQuery();
        return resultSet;
    }

    @Override
    public Object update(PreparedStatement statement, MappedStatement mappedStatement) throws SQLException {
        statementSetter.setter(statement, mappedStatement);
        return statement.executeUpdate();
    }

    @Override
    public Object batch(PreparedStatement statement, MappedStatement mappedStatement) throws SQLException {
        BatchMappedStatement batchMappedStatement = (BatchMappedStatement) mappedStatement;
        List<Object> resultList = new ArrayList<>();
        while (batchMappedStatement.hasNext()) {
            BatchMappedStatement nextBatchMappedStatement = batchMappedStatement.next();
            List<MappedStatement> mappedStatementList = nextBatchMappedStatement.getMappedStatementList();
            for (MappedStatement ms : mappedStatementList) {
                statementSetter.setter(statement, ms);
                statement.addBatch();
            }
            int[] result = statement.executeBatch();
            statement.clearBatch();
            resultList.add(result);
        }
        return resultList;
    }

    @Override
    public PreparedStatement prepare(Connection connection, MappedStatement mappedStatement) throws SQLException {
        return connection.prepareStatement(mappedStatement.getSql());
    }
}
