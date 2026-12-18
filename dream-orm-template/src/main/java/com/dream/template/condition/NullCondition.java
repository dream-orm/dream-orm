package com.dream.template.condition;

import com.dream.system.util.SystemUtil;

import java.lang.reflect.Field;

/**
 * 空值条件，生成字段 IS NULL 判断。
 */
public class NullCondition implements Condition {

    @Override
    public String getCondition(String column, Field field) {
        return SystemUtil.key(column) + " is null";
    }
}
