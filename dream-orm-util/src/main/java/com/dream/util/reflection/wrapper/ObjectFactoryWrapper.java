package com.dream.util.reflection.wrapper;

import com.dream.util.common.NonCollection;
import com.dream.util.reflect.ReflectUtil;
import com.dream.util.reflection.factory.ObjectFactory;

import java.util.*;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 对象工厂选择器。
 * 根据目标类型选择最具体的 {@link ObjectFactory} 实现，并负责在目标为空时创建合适的容器实例。
 * 类型选择结果可由 {@link com.dream.util.common.ObjectWrapper} 缓存，减少重复判断。
 */
public interface ObjectFactoryWrapper {
    static ObjectFactoryWrapper wrapper(Class type) {
        if (ReflectUtil.isBaseClass(type)) {
            return new BasicObjectFactoryWrapper();
        } else if (type.isAssignableFrom(ArrayDeque.class)) {
            return new ArrayDequeObjectFactoryWrapper();
        } else if (type.isAssignableFrom(ArrayList.class)) {
            return new ArrayListObjectFactoryWrapper();
        } else if (type.isAssignableFrom(HashMap.class)) {
            return new HashMapObjectFactoryWrapper();
        } else if (type.isAssignableFrom(HashSet.class)) {
            return new HashSetObjectFactoryWrapper();
        } else if (type.isAssignableFrom(TreeSet.class)) {
            return new TreeSetObjectFactoryWrapper();
        } else if (type.isAssignableFrom(TreeMap.class)) {
            return new TreeMapObjectFactoryWrapper();
        } else if (type.isAssignableFrom(ConcurrentHashMap.class)) {
            return new ConcurrentHashMapObjectFactoryWrapper();
        } else if (type.isAssignableFrom(LinkedList.class)) {
            return new LinkedListObjectFactoryWrapper();
        } else if (type.isAssignableFrom(LinkedHashSet.class)) {
            return new LinkedHashSetObjectFactoryWrapper();
        } else if (type.isAssignableFrom(NonCollection.class)) {
            return new NonCollectionObjectFactoryWrapper();
        } else if (Collection.class.isAssignableFrom(type)) {
            return new CollectionObjectFactoryWrapper(type);
        } else if (Map.class.isAssignableFrom(type)) {
            return new MapObjectFactoryWrapper(type);
        } else if (type.isArray()) {
            return new ArrayObjectFactoryWrapper();
        } else {
            return new BeanObjectFactoryWrapper(type);
        }
    }

    default ObjectFactory newObjectFactory() {
        return newObjectFactory(null);
    }

    ObjectFactory newObjectFactory(Object target);

}
