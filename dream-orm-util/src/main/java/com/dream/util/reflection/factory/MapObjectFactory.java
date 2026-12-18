package com.dream.util.reflection.factory;


import java.util.Map;

/**
 * Map 类型对象工厂。
 * 直接把属性名作为 Map 键进行读写，适用于动态参数和列名到值的映射结果。
 */
public class MapObjectFactory implements ObjectFactory {
    private final Map result;

    public MapObjectFactory(Map<String, Object> target) {
        this.result = target;
    }

    @Override
    public void set(String property, Object value) {
        result.put(property, value);
    }

    @Override
    public Object get(String property) {
        return result.get(property);
    }

    @Override
    public boolean contains(String property) {
        return result.containsKey(property);
    }

    @Override
    public Object getObject() {
        return result;
    }
}
