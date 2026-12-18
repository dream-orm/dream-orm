package com.dream.util.reflection.wrapper;


import com.dream.util.reflection.factory.LinkedHashSetObjectFactory;
import com.dream.util.reflection.factory.ObjectFactory;

import java.util.LinkedHashSet;

/**
 * {@link LinkedHashSet} 对象工厂选择器。
 */
public class LinkedHashSetObjectFactoryWrapper implements ObjectFactoryWrapper {
    @Override
    public ObjectFactory newObjectFactory(Object target) {
        if (target == null) {
            return new LinkedHashSetObjectFactory(new LinkedHashSet());
        } else {
            return new LinkedHashSetObjectFactory((LinkedHashSet) target);
        }
    }
}
