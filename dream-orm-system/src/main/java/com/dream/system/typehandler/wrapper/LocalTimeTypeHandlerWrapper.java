package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.LocalTimeTypeHandler;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.Types;
import java.time.LocalTime;

/**
 * LocalTime 类型处理器注册器。
 * 将 LocalTime 绑定到 JDBC TIME 和 NULL 类型。
 */
public class LocalTimeTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<LocalTime> getTypeHandler() {
        return new LocalTimeTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(LocalTime.class, Types.TIME),
                TypeUtil.hash(LocalTime.class, Types.NULL)
        };
    }
}
