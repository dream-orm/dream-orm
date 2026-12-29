package com.dream.util.reflection.wrapper;


import com.dream.util.reflection.factory.BasicObjectFactory;
import com.dream.util.reflection.factory.ObjectFactory;

/**
 * 标量类型对象工厂的选择器，创建 {@link BasicObjectFactory}。
 */
public class BasicObjectFactoryWrapper implements ObjectFactoryWrapper {
    @Override
    public ObjectFactory newObjectFactory(Object target) {
        return new BasicObjectFactory(target);
    }
}
