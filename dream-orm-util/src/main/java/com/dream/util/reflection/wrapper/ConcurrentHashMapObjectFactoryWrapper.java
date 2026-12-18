package com.dream.util.reflection.wrapper;


import com.dream.util.reflection.factory.ConcurrentHashMapObjectFactory;
import com.dream.util.reflection.factory.ObjectFactory;

import java.util.concurrent.ConcurrentHashMap;

/**
 * {@link ConcurrentHashMap} 对象工厂选择器。
 */
public class ConcurrentHashMapObjectFactoryWrapper implements ObjectFactoryWrapper {

    @Override
    public ObjectFactory newObjectFactory(Object target) {
        if (target == null) {
            return new ConcurrentHashMapObjectFactory(new ConcurrentHashMap(4));
        } else {
            return new ConcurrentHashMapObjectFactory((ConcurrentHashMap) target);
        }
    }
}
