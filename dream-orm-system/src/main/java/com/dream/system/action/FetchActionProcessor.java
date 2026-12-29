package com.dream.system.action;

import com.dream.system.config.Configuration;
import com.dream.system.config.MappedParam;
import com.dream.system.config.MappedStatement;
import com.dream.system.config.MethodInfo;
import com.dream.system.core.session.Session;
import com.dream.util.common.ObjectMap;
import com.dream.util.common.ObjectWrapper;
import com.dream.util.exception.DreamRunTimeException;
import com.dream.util.reflect.ReflectUtil;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;

/**
 * 字段关联查询动作处理器。
 * 对主查询的每一行结果，以当前行属性编译并执行字段关联查询，再把结果写回目标字段；
 * 开启复用时会缓存按字段生成的 MappedStatement，仅刷新每次调用变化的参数值。
 */
public class FetchActionProcessor implements ActionProcessor {
    private String fieldName;
    private MethodInfo methodInfo;
    private boolean reuse;

    @Override
    public void init(Field field, Map<String, Object> paramMap, Configuration configuration) {
        this.fieldName = field.getName();
        String sql = (String) paramMap.get("value");
        this.reuse = (boolean) paramMap.get("reuse");
        this.methodInfo = new MethodInfo()
                .setConfiguration(configuration)
                .setRowType(ReflectUtil.getRowType(field.getGenericType()))
                .setColType(ReflectUtil.getColType(field.getGenericType()))
                .setSql(sql);
    }

    @Override
    public void loop(Object row, MappedStatement mappedStatement, Session session) {
        if (row != null) {
            Object result;
            ObjectMap objectRow = new ObjectMap(row);
            if (reuse) {
                String key = "fetch:" + fieldName;
                MappedStatement statement = (MappedStatement) mappedStatement.get(key);
                if (statement == null) {
                    try {
                        statement = session.getConfiguration().getDialectFactory().compile(methodInfo, objectRow);
                        mappedStatement.put(key, statement);
                    } catch (Exception e) {
                        throw DreamRunTimeException.of("编译字段" + fieldName + "的关联查询方法" + methodInfo.getId() + "失败", e);
                    }
                } else {
                    List<MappedParam> mappedParamList = statement.getMappedParamList();
                    if (mappedParamList != null && !mappedParamList.isEmpty()) {
                        ObjectWrapper objectWrapper = ObjectWrapper.wrapper(objectRow);
                        for (MappedParam mappedParam : mappedParamList) {
                            mappedParam.setParamValue(objectWrapper.get(mappedParam.getParamName()));
                        }
                        statement = new MappedStatement.Builder(statement).mappedParamList(mappedParamList).build();
                    }
                }
                result = session.execute(statement);
            } else {
                result = session.execute(methodInfo, objectRow);
            }
            if (result != null) {
                ObjectWrapper wrapper = ObjectWrapper.wrapper(row);
                wrapper.set(fieldName, result);
            }
        }
    }
}
