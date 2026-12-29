package com.dream.util.reflection.factory;

import java.util.TreeSet;

/**
 * {@link TreeSet} 专用对象工厂，写入时按照集合排序规则追加元素。
 */
public class TreeSetObjectFactory extends CollectionObjectFactory {

    public TreeSetObjectFactory() {
        this(new TreeSet());
    }

    public TreeSetObjectFactory(TreeSet target) {
        super(target);
    }

}
