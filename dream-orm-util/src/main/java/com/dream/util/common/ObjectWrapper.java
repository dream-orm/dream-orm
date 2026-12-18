package com.dream.util.common;

import com.dream.util.reflection.factory.ObjectFactory;
import com.dream.util.reflection.wrapper.ObjectFactoryWrapper;

import java.util.Map;
import java.util.StringTokenizer;
import java.util.concurrent.ConcurrentHashMap;

/**
 * 对象属性读写门面。
 * 按目标类型选择并缓存 {@link ObjectFactoryWrapper}，支持普通属性及 {@code a.b.c} 形式的嵌套路径访问，
 * 为模板变量、结果行和动态参数提供统一的反射读写入口。
 */
public class ObjectWrapper {
    static Map<Class, ObjectFactoryWrapper> factoryWrapperMap = new ConcurrentHashMap<>(4);
    private final ObjectFactory objectFactory;

    ObjectWrapper(ObjectFactory objectFactory) {
        this.objectFactory = objectFactory;
    }

    public static ObjectWrapper wrapper(Object target) {
        return wrapper(target, true);
    }

    public static ObjectWrapper wrapper(Object target, boolean cache) {
        return wrapper(target.getClass(), target, cache);
    }

    public static ObjectWrapper wrapper(Class type) {
        return wrapper(type, true);
    }

    public static ObjectWrapper wrapper(Class type, boolean cache) {
        return wrapper(type, null, cache);
    }

    private static ObjectWrapper wrapper(Class type, Object target, boolean cache) {
        ObjectFactoryWrapper factoryWrapper;
        if (cache) {
            factoryWrapper = factoryWrapperMap.computeIfAbsent(type, ObjectFactoryWrapper::wrapper);
        } else {
            factoryWrapper = ObjectFactoryWrapper.wrapper(type);
        }
        return new ObjectWrapper(factoryWrapper.newObjectFactory(target));
    }

    public static ObjectFactoryWrapper remove(Class<?> type) {
        return factoryWrapperMap.remove(type);
    }

    public static void clear() {
        factoryWrapperMap.clear();
    }

    public void set(String property, Object value) {
        if (!ObjectUtil.isNull(property) && property.indexOf(".") >= 0) {
            StringTokenizer tokenizer = new StringTokenizer(property, ".");
            ObjectFactory targetFactory = objectFactory;
            String token = tokenizer.nextToken();
            while (tokenizer.hasMoreTokens()) {
                Object targetObject = targetFactory.get(token);
                ObjectWrapper wrapper = ObjectWrapper.wrapper(targetObject);
                targetFactory = wrapper.objectFactory;
                token = tokenizer.nextToken();
            }
            targetFactory.set(token, value);
        } else {
            objectFactory.set(property, value);
        }
    }

    public Object get(String property) {
        if (!ObjectUtil.isNull(property) && property.indexOf(".") >= 0) {
            StringTokenizer tokenizer = new StringTokenizer(property, ".");
            ObjectFactory targetFactory = objectFactory;
            String token = tokenizer.nextToken();
            Object value = targetFactory.get(token);
            while (tokenizer.hasMoreTokens()) {
                ObjectWrapper wrapper = ObjectWrapper.wrapper(value);
                targetFactory = wrapper.objectFactory;
                token = tokenizer.nextToken();
                value = targetFactory.get(token);
            }
            return value;
        }
        return objectFactory.get(property);
    }

    /**
     * 判断是否可以通过当前对象读取指定属性路径。
     */
    public boolean contains(String property) {
        if (ObjectUtil.isNull(property)) {
            return false;
        }
        if (property.indexOf(".") < 0) {
            return objectFactory.contains(property);
        }
        StringTokenizer tokenizer = new StringTokenizer(property, ".");
        ObjectFactory targetFactory = objectFactory;
        while (tokenizer.hasMoreTokens()) {
            String token = tokenizer.nextToken();
            if (!targetFactory.contains(token)) {
                return false;
            }
            if (!tokenizer.hasMoreTokens()) {
                return true;
            }
            Object target = targetFactory.get(token);
            if (target == null) {
                return false;
            }
            targetFactory =
                    ObjectWrapper.wrapper(target).objectFactory;
        }
        return false;
    }

    public Object getObject() {
        return objectFactory.getObject();
    }
}
