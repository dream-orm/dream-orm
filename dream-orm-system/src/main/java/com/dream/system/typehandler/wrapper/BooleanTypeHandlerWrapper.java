package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.BooleanTypeHandler;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.Types;

/**
 * {@link Boolean} 类型转换器注册包装。
 * 覆盖 BOOLEAN、BIT 及常见数值型布尔列编码，并返回 {@link BooleanTypeHandler}。
 */
public class BooleanTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<Boolean> getTypeHandler() {
        return new BooleanTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(Object.class, Types.BOOLEAN),
                TypeUtil.hash(boolean.class, Types.BOOLEAN),
                TypeUtil.hash(Boolean.class, Types.BOOLEAN),
                TypeUtil.hash(boolean.class, Types.BIT),
                TypeUtil.hash(Boolean.class, Types.BIT),
                TypeUtil.hash(boolean.class, Types.TINYINT),
                TypeUtil.hash(Boolean.class, Types.TINYINT),
                TypeUtil.hash(boolean.class, Types.SMALLINT),
                TypeUtil.hash(Boolean.class, Types.SMALLINT),
                TypeUtil.hash(boolean.class, Types.INTEGER),
                TypeUtil.hash(Boolean.class, Types.INTEGER),
                TypeUtil.hash(boolean.class, Types.NUMERIC),
                TypeUtil.hash(Boolean.class, Types.NUMERIC),
                TypeUtil.hash(boolean.class, Types.BIGINT),
                TypeUtil.hash(Boolean.class, Types.BIGINT),
                TypeUtil.hash(boolean.class, Types.NULL),
                TypeUtil.hash(Boolean.class, Types.NULL),
        };
    }

}
