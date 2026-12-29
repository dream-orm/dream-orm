package com.dream.util.reflection.factory;


/**
 * 标量对象的对象工厂。
 * 不解析属性名，读取时返回原值，写入时直接替换所承载的对象。
 */
public class BasicObjectFactory implements ObjectFactory {
    private Object result;

    public BasicObjectFactory(Object target) {
        result = target;
    }

    @Override
    public void set(String property, Object value) {
        this.result = value;
    }

    @Override
    public Object get(String property) {
        return result;
    }

    @Override
    public boolean contains(String property) {
        return true;
    }

    @Override
    public Object getObject() {
        return result;
    }
}
