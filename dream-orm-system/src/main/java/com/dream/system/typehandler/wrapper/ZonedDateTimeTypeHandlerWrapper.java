package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.handler.ZonedDateTimeTypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.Types;
import java.time.ZonedDateTime;

/**
 * ZonedDateTime 类型处理器注册器。
 * 注册带时区时间戳、时间戳、日期及 NULL 类型映射。
 */
public class ZonedDateTimeTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<ZonedDateTime> getTypeHandler() {
        return new ZonedDateTimeTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(ZonedDateTime.class, Types.TIMESTAMP_WITH_TIMEZONE),
                TypeUtil.hash(ZonedDateTime.class, Types.TIMESTAMP),
                TypeUtil.hash(ZonedDateTime.class, Types.DATE),
                TypeUtil.hash(ZonedDateTime.class, Types.NULL)
        };
    }
}
