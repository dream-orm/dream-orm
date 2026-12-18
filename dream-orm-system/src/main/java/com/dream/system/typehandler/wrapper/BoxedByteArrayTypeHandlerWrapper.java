package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.BoxedByteArrayTypeHandler;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.Types;

/**
 * Byte[] 类型处理器注册器。
 * 将装箱字节数组绑定到 BINARY、VARBINARY、LONGVARBINARY、BLOB 和 NULL 类型。
 */
public class BoxedByteArrayTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<Byte[]> getTypeHandler() {
        return new BoxedByteArrayTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(Byte[].class, Types.BINARY),
                TypeUtil.hash(Byte[].class, Types.VARBINARY),
                TypeUtil.hash(Byte[].class, Types.LONGVARBINARY),
                TypeUtil.hash(Byte[].class, Types.BLOB),
                TypeUtil.hash(Byte[].class, Types.NULL)
        };
    }
}
