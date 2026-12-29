package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.handler.UUIDTypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.Types;
import java.util.UUID;

/**
 * UUID 类型处理器注册器。
 * 同时支持原生 OTHER 类型与字符、大文本类型的 UUID 转换。
 */
public class UUIDTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<UUID> getTypeHandler() {
        return new UUIDTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(UUID.class, Types.OTHER),
                TypeUtil.hash(UUID.class, Types.CHAR),
                TypeUtil.hash(UUID.class, Types.VARCHAR),
                TypeUtil.hash(UUID.class, Types.NCHAR),
                TypeUtil.hash(UUID.class, Types.NVARCHAR),
                TypeUtil.hash(UUID.class, Types.LONGVARCHAR),
                TypeUtil.hash(UUID.class, Types.LONGNVARCHAR),
                TypeUtil.hash(UUID.class, Types.CLOB),
                TypeUtil.hash(UUID.class, Types.NCLOB),
                TypeUtil.hash(UUID.class, Types.NULL)
        };
    }
}
