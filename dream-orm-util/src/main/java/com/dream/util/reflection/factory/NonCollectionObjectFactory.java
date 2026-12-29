package com.dream.util.reflection.factory;


import com.dream.util.common.NonCollection;


/**
 * 单值非集合结果的对象工厂。
 * 写入时存入 {@link NonCollection}，任意属性读取都返回其中承载的单个对象。
 */
public class NonCollectionObjectFactory implements ObjectFactory {
    private final NonCollection result;

    public NonCollectionObjectFactory() {
        this(new NonCollection());
    }

    public NonCollectionObjectFactory(NonCollection target) {
        this.result = target;
    }

    @Override
    public void set(String property, Object value) {
        result.add(value);
    }

    @Override
    public Object get(String property) {
        return result.getObject();
    }

    @Override
    public boolean contains(String property) {
        return true;
    }

    @Override
    public Object getObject() {
        return result.getObject();
    }
}
