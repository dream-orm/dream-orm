package com.dream.util.reflection.factory;


import java.util.HashMap;

/**
 * {@link HashMap} 专用对象工厂，以属性名直接读写哈希表项。
 */
public class HashMapObjectFactory extends MapObjectFactory {
    public HashMapObjectFactory() {
        super(new HashMap<>(8));
    }

    public HashMapObjectFactory(HashMap<String, Object> target) {
        super(target);
    }
}
