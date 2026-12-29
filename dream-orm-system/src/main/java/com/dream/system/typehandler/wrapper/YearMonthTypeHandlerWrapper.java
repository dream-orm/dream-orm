package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.handler.YearMonthTypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.Types;
import java.time.YearMonth;

/**
 * YearMonth 类型处理器注册器。
 * 将 YearMonth 绑定到 DATE、字符类型及 NULL 类型映射。
 */
public class YearMonthTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<YearMonth> getTypeHandler() {
        return new YearMonthTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(YearMonth.class, Types.DATE),
                TypeUtil.hash(YearMonth.class, Types.CHAR),
                TypeUtil.hash(YearMonth.class, Types.VARCHAR),
                TypeUtil.hash(YearMonth.class, Types.NCHAR),
                TypeUtil.hash(YearMonth.class, Types.NVARCHAR),
                TypeUtil.hash(YearMonth.class, Types.NULL)
        };
    }
}
