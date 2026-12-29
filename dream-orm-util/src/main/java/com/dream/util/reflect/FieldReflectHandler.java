package com.dream.util.reflect;

import java.lang.reflect.Field;
import java.util.Arrays;
import java.util.List;

/**
 * 字段反射处理器。
 * 仅返回当前类声明的字段，类层级遍历由 {@link ReflectLoader} 按继承关系完成。
 */
public class FieldReflectHandler implements ReflectHandler<Field> {
    @Override
    public List<Field> doHandler(Class type) {
        return Arrays.asList(type.getDeclaredFields());
    }
}
