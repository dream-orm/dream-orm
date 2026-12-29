package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.BlobInputStreamTypeHandler;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.io.InputStream;
import java.sql.Types;

/**
 * 输入流类型转换器注册包装。
 * 将 InputStream 与 BLOB 列关联，并返回 {@link BlobInputStreamTypeHandler} 处理二进制流读写。
 */
public class BlobInputStreamTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<InputStream> getTypeHandler() {
        return new BlobInputStreamTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(Object.class, Types.BLOB),
                TypeUtil.hash(InputStream.class, Types.BLOB),
                TypeUtil.hash(InputStream.class, Types.NULL),
        };
    }

}
