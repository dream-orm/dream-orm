package com.dream.jdbc.core;

import com.dream.system.config.MappedStatement;
import com.dream.system.typehandler.TypeHandlerNotFoundException;
import com.dream.system.typehandler.factory.TypeHandlerFactory;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.util.exception.DreamRunTimeException;

import java.sql.PreparedStatement;
import java.sql.SQLException;
import java.sql.Types;

/**
 * 原生 JDBC 参数绑定器。
 * 按位置将参数委托给匹配的 TypeHandler；null 参数使用 Types.NULL 语义绑定，缺少转换器时抛出明确错误。
 */
public class JdbcStatementSetter implements StatementSetter {
    private Object[] args;

    public JdbcStatementSetter(Object[] args) {
        this.args = args;
    }

    @Override
    public void setter(PreparedStatement ps, MappedStatement mappedStatement) throws SQLException {
        TypeHandlerFactory typeHandlerFactory = mappedStatement.getConfiguration().getTypeHandlerFactory();
        if (args != null && args.length > 0) {
            for (int i = 0; i < args.length; i++) {
                Object arg = args[i];
                if (arg == null) {
                    ps.setNull(i + 1, Types.NULL);
                } else {
                    TypeHandler typeHandler;
                    try {
                        typeHandler = typeHandlerFactory.getTypeHandler(arg.getClass(), Types.NULL);
                    } catch (TypeHandlerNotFoundException e) {
                        throw DreamRunTimeException.of("绑定第" + (i + 1) + "个参数失败：类型" + arg.getClass().getName() + "找不到类型转换器，sql=" + mappedStatement.getSql(), e);
                    }
                    typeHandler.setParam(ps, i + 1, arg, Types.NULL);
                }
            }
        }
    }
}
