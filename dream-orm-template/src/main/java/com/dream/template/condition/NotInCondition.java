package com.dream.template.condition;

import com.dream.antlr.util.AntlrUtil;
import com.dream.system.antlr.invoker.ForEachInvoker;
import com.dream.system.util.SystemUtil;

import java.lang.reflect.Field;

/**
 * 不在集合条件，将参数集合展开为 SQL NOT IN 表达式。
 */
public class NotInCondition implements Condition {

    @Override
    public String getCondition(String column, Field field) {
        return SystemUtil.key(column) + " not in (" + AntlrUtil.invokerSQL(ForEachInvoker.FUNCTION, field.getName()) + ")";
    }
}
