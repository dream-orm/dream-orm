package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.SqlDateTypeHandler;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.Date;
import java.sql.Types;

/**
 * java.sql.Date 类型处理器注册器。
 * 仅在 JDBC DATE 或 NULL 类型下选择，避免与保留毫秒信息的 java.util.Date 混用。
 */
public class SqlDateTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<Date> getTypeHandler() {
        return new SqlDateTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(Object.class, Types.DATE),
                TypeUtil.hash(Date.class, Types.DATE),
                TypeUtil.hash(Date.class, Types.NULL)
        };
    }

}
