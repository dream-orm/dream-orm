package com.dream.jdbc.core;

import com.dream.system.config.MappedStatement;

import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * PreparedStatement 参数绑定策略。
 * 将执行时传入的参数列表绑定到 JDBC 占位符，供原生 JDBC 执行链复用。
 */
public interface StatementSetter {
    void setter(PreparedStatement ps, MappedStatement mappedStatement) throws SQLException;
}
