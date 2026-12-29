package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.OffsetTimeTypeHandler;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.Types;
import java.time.OffsetTime;

/**
 * OffsetTime 类型处理器注册器。
 * 注册带时区时间、兼容 TIME、文本及 NULL 类型映射。
 */
public class OffsetTimeTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<OffsetTime> getTypeHandler() {
        return new OffsetTimeTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(OffsetTime.class, Types.TIME_WITH_TIMEZONE),
                TypeUtil.hash(OffsetTime.class, Types.TIME),
                TypeUtil.hash(OffsetTime.class, Types.VARCHAR),
                TypeUtil.hash(OffsetTime.class, Types.NULL)
        };
    }
}
