package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.LocalDateTypeHandler;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.Types;
import java.time.LocalDate;

/**
 * {@link LocalDate} 类型转换器注册包装。
 * 声明日期相关 JDBC 类型注册键，并返回 {@link LocalDateTypeHandler}。
 */
public class LocalDateTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<LocalDate> getTypeHandler() {
        return new LocalDateTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(LocalDate.class, Types.DATE),
                TypeUtil.hash(LocalDate.class, Types.NULL),
                TypeUtil.hash(LocalDate.class, Types.TIMESTAMP),
        };
    }

}
