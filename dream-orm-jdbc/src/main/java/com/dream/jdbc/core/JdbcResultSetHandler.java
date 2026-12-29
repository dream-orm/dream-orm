package com.dream.jdbc.core;

import com.dream.jdbc.row.RowMapping;
import com.dream.system.config.MappedStatement;
import com.dream.system.core.resultsethandler.ResultSetHandler;

import java.sql.ResultSet;
import java.sql.SQLException;
import java.util.ArrayList;
import java.util.List;

/**
 * 原生 JDBC 结果映射器。
 * 通过 RowMapping 将 ResultSet 各行动态转换为标量、Bean 或 Map；可复用 Configuration 的 TypeHandler 与表元数据，
 * 但不使用默认结果集的嵌套对象映射流程。
 */
public class JdbcResultSetHandler implements ResultSetHandler {
    private RowMapping rowMapping;

    public JdbcResultSetHandler(RowMapping rowMapping) {
        this.rowMapping = rowMapping;
    }

    @Override
    public Object result(ResultSet resultSet, MappedStatement mappedStatement) throws SQLException {
        rowMapping.init(resultSet.getMetaData(), mappedStatement.getConfiguration());
        List<Object> resultList = new ArrayList<>();
        while (resultSet.next()) {
            resultList.add(rowMapping.mapTow(resultSet));
        }
        return resultList;
    }
}
