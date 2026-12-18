package com.dream.util.reflection.factory;


import java.util.ArrayDeque;

/**
 * {@link ArrayDeque} 专用对象工厂，保留双端队列的集合读写语义。
 */
public class ArrayDequeObjectFactory extends CollectionObjectFactory {
    public ArrayDequeObjectFactory() {
        this(new ArrayDeque());
    }

    public ArrayDequeObjectFactory(ArrayDeque target) {
        super(target);
    }
}
