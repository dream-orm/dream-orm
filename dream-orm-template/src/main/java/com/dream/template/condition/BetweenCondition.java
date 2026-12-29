package com.dream.template.condition;

import com.dream.antlr.util.AntlrUtil;
import com.dream.system.antlr.invoker.BetweenInvoker;
import com.dream.system.util.SystemUtil;
import com.dream.util.exception.DreamRunTimeException;

import java.lang.reflect.Field;
import java.util.Collection;

/**
 * 区间条件，将两个边界值组合为 SQL BETWEEN 表达式。
 */
public class BetweenCondition implements Condition {

    @Override
    public String getCondition(String column, Field field) {
        Class<?> type = field.getType();
        if (Collection.class.isAssignableFrom(type) || type.isArray()) {
            return AntlrUtil.invokerSQL(BetweenInvoker.FUNCTION, SystemUtil.key(column), field.getName());
        } else {
            throw new DreamRunTimeException("between字段类型必须是集合或数组");
        }
    }
}
