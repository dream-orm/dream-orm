package com.dream.jdbc.row;

import com.dream.system.config.Configuration;

import java.sql.ResultSet;
import java.sql.ResultSetMetaData;
import java.sql.SQLException;

/**
 * JDBC 行映射策略。
 * 在首次使用时根据 ResultSetMetaData 预计算列映射，随后把当前行转换为标量、Bean 或 Map。
 */
public interface RowMapping<T> {

    default void init(ResultSetMetaData metaData, Configuration configuration) throws SQLException {

    }

    T mapTow(ResultSet resultSet) throws SQLException;

}
