package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.ByteTypeHandler;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.Types;

/**
 * {@link Byte} 类型转换器注册包装。
 * 声明字节与整数类 JDBC 类型注册键，并返回 {@link ByteTypeHandler}。
 */
public class ByteTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<Byte> getTypeHandler() {
        return new ByteTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(Object.class, Types.BIT),
                TypeUtil.hash(byte.class, Types.BIT),
                TypeUtil.hash(Byte.class, Types.BIT),
                TypeUtil.hash(Object.class, Types.TINYINT),
                TypeUtil.hash(byte.class, Types.TINYINT),
                TypeUtil.hash(Byte.class, Types.TINYINT),
                TypeUtil.hash(byte.class, Types.NULL),
                TypeUtil.hash(Byte.class, Types.NULL),
        };
    }

}
