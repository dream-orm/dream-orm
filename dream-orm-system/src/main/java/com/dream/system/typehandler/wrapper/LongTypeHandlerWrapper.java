package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.LongTypeHandler;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.Types;

/**
 * {@link Long} 类型转换器注册包装。
 * 声明整型 JDBC 类型注册键，并返回 {@link LongTypeHandler}。
 */
public class LongTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<Long> getTypeHandler() {
        return new LongTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(Object.class, Types.BIGINT),
                TypeUtil.hash(long.class, Types.BIGINT),
                TypeUtil.hash(Long.class, Types.BIGINT),
                TypeUtil.hash(long.class, Types.INTEGER),
                TypeUtil.hash(Long.class, Types.INTEGER),
                TypeUtil.hash(long.class, Types.NUMERIC),
                TypeUtil.hash(Long.class, Types.NUMERIC),
                TypeUtil.hash(long.class, Types.NULL),
                TypeUtil.hash(Long.class, Types.NULL),
        };
    }

}
