package com.dream.system.core.executor;

import java.sql.SQLException;

/**
 * 执行器内部使用的单参数函数。
 * 与普通函数式接口的区别是允许回调直接抛出 {@link SQLException}，便于 JdbcExecutor 透传 JDBC 错误。
 */
@FunctionalInterface
interface Function<T, R> {
    R apply(T t) throws SQLException;
}
