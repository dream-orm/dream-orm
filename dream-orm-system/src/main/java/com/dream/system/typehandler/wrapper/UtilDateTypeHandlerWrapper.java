package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.handler.UtilDateTypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.Types;
import java.util.Date;

/**
 * {@link java.util.Date} 类型转换器注册包装。
 * 为 DATE、TIMESTAMP 等 JDBC 类型选择 {@link UtilDateTypeHandler}，兼顾通用日期和 SQL 时间戳列。
 */
public class UtilDateTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<Date> getTypeHandler() {
        return new UtilDateTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(Object.class, Types.DATE),
                TypeUtil.hash(Date.class, Types.DATE),
                TypeUtil.hash(Date.class, Types.NULL),
                TypeUtil.hash(Date.class, Types.TIMESTAMP),
        };
    }

}
