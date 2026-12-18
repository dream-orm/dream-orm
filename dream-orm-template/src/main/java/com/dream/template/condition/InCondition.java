package com.dream.template.condition;

import com.dream.antlr.util.AntlrUtil;
import com.dream.system.antlr.invoker.ForEachInvoker;
import com.dream.system.util.SystemUtil;

import java.lang.reflect.Field;

/**
 * 集合成员条件，将参数集合展开为 SQL IN 表达式。
 */
public class InCondition implements Condition {

    @Override
    public String getCondition(String column, Field field) {
        return SystemUtil.key(column) + " in (" + AntlrUtil.invokerSQL(ForEachInvoker.FUNCTION, field.getName()) + ")";
    }
}
