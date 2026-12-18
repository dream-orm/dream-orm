package com.dream.template.condition;

import com.dream.antlr.util.AntlrUtil;
import com.dream.system.antlr.invoker.MarkInvoker;
import com.dream.system.util.SystemUtil;

import java.lang.reflect.Field;

/**
 * 逗号列表包含条件，通过 FIND_IN_SET 判断字段是否包含指定元素。
 */
public class InStrCondition implements Condition {

    @Override
    public String getCondition(String column, Field field) {
        return "FIND_IN_SET(" + AntlrUtil.invokerSQL(MarkInvoker.FUNCTION, field.getName()) + "," + SystemUtil.key(column) + ")>0";
    }
}
