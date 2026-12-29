package com.dream.template.util;

import java.util.List;

/**
 * 模板元数据工具静态门面。
 * 暴露实体查询条件与固定排序的解析结果，供 SQL 包装器和链式条件构建逻辑复用。
 */
public class TemplateUtil {
    private static ConditionUtil conditionUtil = new ConditionUtil();

    public static List<ConditionObject> getCondition(Class<?> type) {
        return conditionUtil.getCondition(type);
    }

    public static List<SortObject> getSort(Class<?> type) {
        return conditionUtil.getSort(type);
    }
}
