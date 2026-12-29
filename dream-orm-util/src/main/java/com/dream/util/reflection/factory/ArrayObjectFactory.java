package com.dream.util.reflection.factory;

import java.lang.reflect.Array;

/**
 * 数组类型对象工厂。
 * 支持通过数字属性读取对应下标元素，超出范围返回 null；数组结构不可变，因此不支持通过属性写入。
 */
public class ArrayObjectFactory implements ObjectFactory {
    private Object target;

    public ArrayObjectFactory() {
        this(new Object[0]);
    }

    public ArrayObjectFactory(Object target) {
        this.target = target;
    }

    @Override
    public void set(String property, Object value) {
        throw new RuntimeException("unSupport set");
    }

    @Override
    public Object get(String property) {
        if (property != null && Character.isDigit(property.charAt(0))) {
            int index = Integer.parseInt(property);
            int length = Array.getLength(target);
            if (index < length) {
                return Array.get(target, index);
            } else {
                return null;
            }
        } else {
            return target;
        }
    }

    @Override
    public boolean contains(String property) {
        if (property == null || property.isEmpty()
                || !Character.isDigit(property.charAt(0))) {
            return false;
        }
        int index = Integer.parseInt(property);
        return index >= 0 && index < Array.getLength(target);
    }

    @Override
    public Object getObject() {
        return target;
    }
}
