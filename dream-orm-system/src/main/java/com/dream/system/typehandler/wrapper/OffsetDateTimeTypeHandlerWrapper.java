package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.OffsetDateTimeTypeHandler;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.Types;
import java.time.OffsetDateTime;

/**
 * OffsetDateTime 类型处理器注册器。
 * 注册带时区时间戳、时间戳、日期及 NULL 类型映射。
 */
public class OffsetDateTimeTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<OffsetDateTime> getTypeHandler() {
        return new OffsetDateTimeTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(OffsetDateTime.class, Types.TIMESTAMP_WITH_TIMEZONE),
                TypeUtil.hash(OffsetDateTime.class, Types.TIMESTAMP),
                TypeUtil.hash(OffsetDateTime.class, Types.DATE),
                TypeUtil.hash(OffsetDateTime.class, Types.NULL)
        };
    }
}
