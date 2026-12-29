package com.dream.util.reflection.factory;


import java.util.TreeMap;

/**
 * {@link TreeMap} 专用对象工厂，以属性名读写有序映射项。
 */
public class TreeMapObjectFactory extends MapObjectFactory {
    public TreeMapObjectFactory() {
        super(new TreeMap<>());
    }

    public TreeMapObjectFactory(TreeMap treeMap) {
        super(treeMap);
    }

}
