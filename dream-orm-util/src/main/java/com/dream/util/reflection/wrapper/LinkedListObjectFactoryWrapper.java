package com.dream.util.reflection.wrapper;


import com.dream.util.reflection.factory.LinkedListObjectFactory;
import com.dream.util.reflection.factory.ObjectFactory;

import java.util.LinkedList;

/**
 * {@link LinkedList} 对象工厂选择器。
 */
public class LinkedListObjectFactoryWrapper implements ObjectFactoryWrapper {

    @Override
    public ObjectFactory newObjectFactory(Object target) {
        if (target == null) {
            return new LinkedListObjectFactory(new LinkedList());
        } else {
            return new LinkedListObjectFactory((LinkedList) target);
        }
    }
}
