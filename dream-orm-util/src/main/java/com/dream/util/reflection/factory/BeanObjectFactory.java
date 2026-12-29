package com.dream.util.reflection.factory;

import com.dream.util.reflection.wrapper.BeanObjectFactoryWrapper;

/**
 * Java Bean 属性工厂。
 * 将属性读写委托给由 {@link BeanObjectFactoryWrapper} 预先生成的 getter/setter 调用器，避免每次访问重复反射查找。
 */
public class BeanObjectFactory implements ObjectFactory {

    protected BeanObjectFactoryWrapper factoryWrapper;
    Object result;

    public BeanObjectFactory(Object target, BeanObjectFactoryWrapper factoryWrapper) {
        result = target;
        this.factoryWrapper = factoryWrapper;
    }

    @Override
    public void set(String property, Object value) {
        factoryWrapper.set(result, property, value);
    }

    @Override
    public Object get(String property) {
        return get(result, property);
    }

    protected Object get(Object result, String property) {
        return factoryWrapper.get(result, property);
    }

    @Override
    public boolean contains(String property) {
        return factoryWrapper.hasGetter(property);
    }

    @Override
    public Object getObject() {
        return result;
    }
}
