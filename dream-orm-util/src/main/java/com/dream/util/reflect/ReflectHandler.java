package com.dream.util.reflect;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/**
 * 类成员反射遍历策略。
 * {@link #doHandler(Class)} 收集当前类型成员，{@link #goHandler(Class)} 决定后续递归的父类型和接口。
 */
public interface ReflectHandler<T> {
    List<T> doHandler(Class type);

    default List<Class> goHandler(Class type) {
        List<Class> list = new ArrayList();
        Class[] interfaces = type.getInterfaces();
        if (interfaces != null && interfaces.length > 0) {
            list.addAll(Arrays.asList(interfaces));
        }
        Class superclass = type.getSuperclass();
        if (superclass != null && superclass != Object.class) {
            list.add(superclass);
        }
        return list;
    }
}
