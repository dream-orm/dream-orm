package com.dream.util.reflection.factory;


import java.util.ArrayList;

/**
 * {@link ArrayList} 专用对象工厂，支持追加写入和数字下标读取。
 */
public class ArrayListObjectFactory extends CollectionObjectFactory {
    public ArrayListObjectFactory() {
        this(new ArrayList());
    }

    public ArrayListObjectFactory(ArrayList target) {
        super(target);
    }

}
