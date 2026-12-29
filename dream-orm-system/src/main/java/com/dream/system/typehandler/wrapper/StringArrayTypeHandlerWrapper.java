package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.StringArrayTypeHandler;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.Types;

/**
 * {@code String[]} 类型转换器注册包装。
 * 将字符串数组映射到字符和大文本 JDBC 类型，并返回 {@link StringArrayTypeHandler}。
 */
public class StringArrayTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<String[]> getTypeHandler() {
        return new StringArrayTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(String[].class, Types.CHAR),
                TypeUtil.hash(String[].class, Types.CLOB),
                TypeUtil.hash(String[].class, Types.VARCHAR),
                TypeUtil.hash(String[].class, Types.LONGVARCHAR),
                TypeUtil.hash(String[].class, Types.LONGNVARCHAR),
                TypeUtil.hash(String[].class, Types.NVARCHAR),
                TypeUtil.hash(String[].class, Types.NCHAR),
                TypeUtil.hash(String[].class, Types.NCLOB),
                TypeUtil.hash(String[].class, Types.NULL),
        };
    }

}
