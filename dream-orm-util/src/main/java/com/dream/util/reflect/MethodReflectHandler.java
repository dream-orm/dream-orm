package com.dream.util.reflect;

import java.lang.reflect.Method;
import java.util.Arrays;
import java.util.List;

/**
 * 方法反射处理器。
 * 仅收集当前类声明的方法，用于 ORM 解析接口、父类及实现类上的映射方法。
 */
public class MethodReflectHandler implements ReflectHandler<Method> {
    @Override
    public List<Method> doHandler(Class type) {
        return Arrays.asList(type.getDeclaredMethods());
    }
}
