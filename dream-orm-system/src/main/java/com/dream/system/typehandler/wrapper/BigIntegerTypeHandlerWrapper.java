package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.BigIntegerTypeHandler;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.math.BigInteger;
import java.sql.Types;

/**
 * BigInteger 类型处理器注册器。
 * 将 BigInteger 绑定到 BIGINT、DECIMAL、NUMERIC 和 NULL 等 JDBC 类型。
 */
public class BigIntegerTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<BigInteger> getTypeHandler() {
        return new BigIntegerTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(BigInteger.class, Types.BIGINT),
                TypeUtil.hash(BigInteger.class, Types.DECIMAL),
                TypeUtil.hash(BigInteger.class, Types.NUMERIC),
                TypeUtil.hash(BigInteger.class, Types.NULL)
        };
    }
}
