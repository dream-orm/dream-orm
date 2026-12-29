package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.ClobTypeHandler;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.Clob;
import java.sql.Types;

/**
 * Clob 类型处理器注册器。
 * 将 java.sql.Clob 绑定到 CLOB、NCLOB 和 NULL JDBC 类型。
 */
public class ClobTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<Clob> getTypeHandler() {
        return new ClobTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(Clob.class, Types.CLOB),
                TypeUtil.hash(Clob.class, Types.NCLOB),
                TypeUtil.hash(Clob.class, Types.NULL)
        };
    }
}
