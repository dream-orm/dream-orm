package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.ShortTypeHandler;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.Types;

/**
 * {@link Short} 类型转换器注册包装。
 * 声明短整型相关 JDBC 类型注册键，并返回 {@link ShortTypeHandler}。
 */
public class ShortTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<Short> getTypeHandler() {
        return new ShortTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(Object.class, Types.SMALLINT),
                TypeUtil.hash(short.class, Types.SMALLINT),
                TypeUtil.hash(Short.class, Types.SMALLINT),
                TypeUtil.hash(short.class, Types.NULL),
                TypeUtil.hash(Short.class, Types.NULL),
        };
    }

}
