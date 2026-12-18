package com.dream.template.condition;

import com.dream.antlr.util.AntlrUtil;
import com.dream.system.antlr.invoker.MarkInvoker;
import com.dream.system.util.SystemUtil;

import java.lang.reflect.Field;

/**
 * 小于等于条件，生成字段小于或等于参数值的比较表达式。
 */
public class LeqCondition implements Condition {

    @Override
    public String getCondition(String column, Field field) {
        return SystemUtil.key(column) + "<=" + AntlrUtil.invokerSQL(MarkInvoker.FUNCTION, field.getName());
    }
}
