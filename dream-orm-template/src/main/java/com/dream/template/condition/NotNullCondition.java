package com.dream.template.condition;

import com.dream.system.util.SystemUtil;

import java.lang.reflect.Field;

/**
 * 非空条件，生成字段 IS NOT NULL 判断。
 */
public class NotNullCondition implements Condition {

    @Override
    public String getCondition(String column, Field field) {
        return SystemUtil.key(column) + " is not null";
    }
}
