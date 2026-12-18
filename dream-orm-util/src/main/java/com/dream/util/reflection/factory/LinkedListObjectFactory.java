package com.dream.util.reflection.factory;


import java.util.LinkedList;

/**
 * {@link LinkedList} 专用对象工厂，支持集合追加和数字下标读取。
 */
public class LinkedListObjectFactory extends CollectionObjectFactory {
    public LinkedListObjectFactory() {
        this(new LinkedList());
    }

    public LinkedListObjectFactory(LinkedList target) {
        super(target);
    }

}
