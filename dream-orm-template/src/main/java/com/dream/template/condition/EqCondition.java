package com.dream.template.condition;

import com.dream.antlr.util.AntlrUtil;
import com.dream.system.antlr.invoker.ArgInvoker;
import com.dream.system.util.SystemUtil;

import java.lang.reflect.Field;

/**
 * 等于条件，生成字段与参数值的相等比较表达式。
 */
public class EqCondition implements Condition {

    @Override
    public String getCondition(String column, Field field) {
        return SystemUtil.key(column) + "=" + AntlrUtil.invokerSQL(ArgInvoker.FUNCTION, field.getName());
    }
}
