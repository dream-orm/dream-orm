package com.dream.util.reflection.factory;


import java.util.LinkedHashSet;

/**
 * {@link LinkedHashSet} 专用对象工厂，在集合语义之外保留元素插入顺序。
 */
public class LinkedHashSetObjectFactory extends CollectionObjectFactory {
    public LinkedHashSetObjectFactory() {
        this(new LinkedHashSet());
    }

    public LinkedHashSetObjectFactory(LinkedHashSet target) {
        super(target);
    }

}
