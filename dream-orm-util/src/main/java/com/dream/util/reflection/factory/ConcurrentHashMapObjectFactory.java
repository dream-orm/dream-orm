package com.dream.util.reflection.factory;


import java.util.concurrent.ConcurrentHashMap;

/**
 * {@link ConcurrentHashMap} 专用对象工厂，以属性名作为并发 Map 的键。
 */
public class ConcurrentHashMapObjectFactory extends MapObjectFactory {
    public ConcurrentHashMapObjectFactory() {
        super(new ConcurrentHashMap<>());
    }

    public ConcurrentHashMapObjectFactory(ConcurrentHashMap target) {
        super(target);
    }

}
