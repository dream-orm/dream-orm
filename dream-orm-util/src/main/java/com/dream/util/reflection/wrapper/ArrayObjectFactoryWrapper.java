package com.dream.util.reflection.wrapper;


import com.dream.util.reflection.factory.ArrayObjectFactory;
import com.dream.util.reflection.factory.ObjectFactory;


/**
 * 数组类型对象工厂选择器。
 */
public class ArrayObjectFactoryWrapper implements ObjectFactoryWrapper {
    @Override
    public ObjectFactory newObjectFactory(Object target) {
        if (target == null) {
            return new ArrayObjectFactory();
        } else {
            return new ArrayObjectFactory(target);
        }
    }
}
