package com.dream.util.reflection.wrapper;


import com.dream.util.reflect.ReflectUtil;
import com.dream.util.reflection.factory.MapObjectFactory;
import com.dream.util.reflection.factory.ObjectFactory;

import java.util.Map;

/**
 * 通用 Map 类型对象工厂选择器。
 * 目标为空时实例化声明的 Map 类型，否则复用现有 Map，并创建 {@link MapObjectFactory}。
 */
public class MapObjectFactoryWrapper implements ObjectFactoryWrapper {
    private Class<? extends Map> type;

    public MapObjectFactoryWrapper(Class<? extends Map> type) {
        this.type = type;
    }

    @Override
    public ObjectFactory newObjectFactory(Object target) {
        if (target == null) {
            return new MapObjectFactory(ReflectUtil.create(type));
        } else {
            return new MapObjectFactory((Map) target);
        }
    }
}
