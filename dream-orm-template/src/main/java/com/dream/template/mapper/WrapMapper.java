package com.dream.template.mapper;

import com.dream.system.config.Command;
import com.dream.system.config.Configuration;
import com.dream.system.config.MethodInfo;
import com.dream.system.core.session.Session;
import com.dream.system.table.TableInfo;
import com.dream.system.util.SystemUtil;
import com.dream.template.annotation.Wrap;
import com.dream.template.annotation.WrapType;
import com.dream.template.wrap.Wrapper;
import com.dream.util.common.ObjectUtil;
import com.dream.util.common.ObjectWrapper;
import com.dream.util.reflect.ReflectUtil;

import java.lang.reflect.Field;
import java.util.*;

/**
 * 带写入包装器的 Mapper 基类。
 * 在插入或更新前调用 Wrapper 改写参数对象，再交由具体 SQL 构造逻辑使用。
 */
public abstract class WrapMapper extends ValidateMapper {

    public WrapMapper(Session session) {
        super(session);
    }

    @Override
    protected final MethodInfo getValidateMethodInfo(Configuration configuration, TableInfo tableInfo, Class type, Object arg) {
        Map<String, Wrapper> wrapObjectMap = new HashMap<>(4);
        List<Field> fieldList = ReflectUtil.findField(type);
        List<Field> acceptList = new ArrayList<>();
        if (!ObjectUtil.isNull(fieldList)) {
            for (Field field : fieldList) {
                if (!SystemUtil.ignoreField(field)) {
                    if (field.isAnnotationPresent(Wrap.class)) {
                        Wrap wrapAnnotation = field.getDeclaredAnnotation(Wrap.class);
                        WrapType wrapType = wrapAnnotation.wrapType();
                        if (accept(wrapType)) {
                            acceptList.add(field);
                            Wrapper wrapper = ReflectUtil.create(wrapAnnotation.wrapper());
                            wrapper.init(field.getType(), wrapAnnotation.value());
                            wrapObjectMap.put(field.getName(), wrapper);
                        }
                    } else {
                        acceptList.add(field);
                    }
                }
            }
        }
        MethodInfo methodInfo = getWrapMethodInfo(configuration, tableInfo, acceptList, arg);
        if (!wrapObjectMap.isEmpty()) {
            methodInfo.set(WrapObjectMap.class, new WrapObjectMap(wrapObjectMap));
        }
        return methodInfo;
    }

    protected abstract MethodInfo getWrapMethodInfo(Configuration configuration, TableInfo tableInfo, List<Field> fieldList, Object arg);

    @Override
    protected Object execute(MethodInfo methodInfo, Object arg) {
        WrapObjectMap wrapObjectMap = methodInfo.get(WrapObjectMap.class);
        Command command = getCommand();
        if (command == Command.BATCH) {
            List<?> argList = (List<?>) arg;
            if (wrapObjectMap != null) {
                for (int i = 0; i < argList.size(); i++) {
                    wrap(wrapObjectMap, argList.get(i));
                }
            }
        } else {
            if (wrapObjectMap != null) {
                wrap(wrapObjectMap, arg);
            }
        }
        return super.execute(methodInfo, arg);
    }

    protected void wrap(WrapObjectMap wrapObjectMap, Object arg) {
        Iterator<Map.Entry<String, Wrapper>> iterator = wrapObjectMap.wrapObjectMap.entrySet().iterator();
        ObjectWrapper objectWrapper = ObjectWrapper.wrapper(arg);
        while (iterator.hasNext()) {
            Map.Entry<String, Wrapper> entry = iterator.next();
            String key = entry.getKey();
            Object value = objectWrapper.get(key);
            Wrapper wrapper = entry.getValue();
            objectWrapper.set(key, wrapper.wrap(value));
        }
    }

    protected abstract boolean accept(WrapType wrapType);

    class WrapObjectMap {
        private Map<String, Wrapper> wrapObjectMap;

        public WrapObjectMap(Map<String, Wrapper> wrapObjectMap) {
            this.wrapObjectMap = wrapObjectMap;
        }
    }
}
