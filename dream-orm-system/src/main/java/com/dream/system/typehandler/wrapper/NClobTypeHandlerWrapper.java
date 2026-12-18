package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.NClobTypeHandler;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.NClob;
import java.sql.Types;

/**
 * NClob 类型处理器注册器。
 * 将 java.sql.NClob 绑定到 NCLOB、兼容 CLOB 及 NULL JDBC 类型。
 */
public class NClobTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<NClob> getTypeHandler() {
        return new NClobTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(NClob.class, Types.NCLOB),
                TypeUtil.hash(NClob.class, Types.CLOB),
                TypeUtil.hash(NClob.class, Types.NULL)
        };
    }
}
