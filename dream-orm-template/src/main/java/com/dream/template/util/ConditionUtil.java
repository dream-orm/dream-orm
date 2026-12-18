package com.dream.template.util;

import com.dream.template.annotation.Conditional;
import com.dream.template.annotation.Sort;
import com.dream.template.condition.Condition;
import com.dream.util.common.ObjectUtil;
import com.dream.util.reflect.ReflectUtil;

import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;

/**
 * 模板查询元数据解析器。
 * 扫描实体字段上的 {@code @Conditional} 和 {@code @Sort}，转换为查询条件描述与固定排序描述。
 */
class ConditionUtil {
    public List<ConditionObject> getCondition(Class<?> type) {
        List<Field> fieldList = ReflectUtil.findField(type);
        if (!ObjectUtil.isNull(fieldList)) {
            List<ConditionObject> conditionObjectList = new ArrayList<>();
            for (Field field : fieldList) {
                if (field.isAnnotationPresent(Conditional.class)) {
                    Conditional conditionalAnnotation = field.getAnnotation(Conditional.class);
                    String column = conditionalAnnotation.column();
                    if (ObjectUtil.isNull(column)) {
                        column = field.getName();
                    }
                    boolean nullFlag = conditionalAnnotation.nullFlag();
                    boolean or = conditionalAnnotation.or();
                    Class<? extends Condition> conditionType = conditionalAnnotation.value();
                    conditionObjectList.add(new ConditionObject(column, field, nullFlag, or, ReflectUtil.create(conditionType)));
                }
            }
            return conditionObjectList;
        }
        return null;
    }

    public List<SortObject> getSort(Class<?> type) {
        List<Field> fieldList = ReflectUtil.findField(type);
        if (!ObjectUtil.isNull(fieldList)) {
            List<SortObject> sortObjectList = new ArrayList<>();
            for (Field field : fieldList) {
                if (field.isAnnotationPresent(Sort.class)) {
                    Sort sortAnnotation = field.getAnnotation(Sort.class);
                    String column = sortAnnotation.column();
                    if (ObjectUtil.isNull(column)) {
                        column = field.getName();
                    }
                    sortObjectList.add(
                            new SortObject(
                                    column,
                                    sortAnnotation.value().getOrderType()
                            )
                    );
                }
            }
            return sortObjectList;
        }
        return null;
    }

}
