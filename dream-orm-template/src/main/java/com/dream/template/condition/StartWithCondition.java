package com.dream.template.condition;

import com.dream.antlr.util.AntlrUtil;
import com.dream.system.antlr.invoker.MarkInvoker;
import com.dream.system.util.SystemUtil;

import java.lang.reflect.Field;

/**
 * 前缀匹配条件，将参数转换为以该值开头的 LIKE 表达式。
 */
public class StartWithCondition implements Condition {

    @Override
    public String getCondition(String column, Field field) {
        return SystemUtil.key(column) + " like concat(" + AntlrUtil.invokerSQL(MarkInvoker.FUNCTION, field.getName()) + ",'%')";
    }
}
