package com.dream.util.reflect;

import com.dream.util.common.ObjectUtil;
import com.dream.util.exception.DreamRunTimeException;

import java.lang.annotation.Annotation;
import java.lang.reflect.*;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 反射能力统一入口。
 * 封装实例化、成员查找、类加载、基本类型包装、泛型集合元素解析和注解属性读取，
 * 供 MappedStatement、表信息及 TypeHandler 注册流程复用。
 */
public class ReflectUtil {
    private static ReflectLoader reflectLoader = new ReflectLoader();

    public static <T> T create(Class<T> type) {
        if (type == null) {
            throw new DreamRunTimeException("创建实例失败：type不能为null");
        }
        try {
            return type.getConstructor().newInstance();
        } catch (Exception e) {
            try {
                Constructor<T> constructor = type.getDeclaredConstructor();
                constructor.setAccessible(true);
                return constructor.newInstance();
            } catch (Exception exception) {
                throw DreamRunTimeException.of("创建" + DreamRunTimeException.className(type) + "实例失败", exception);
            }
        }
    }

    public static List<Method> findMethod(Class type) {
        return reflectLoader.find(type, new MethodReflectHandler());
    }

    public static List<Field> findField(Class type) {
        return reflectLoader.find(type, new FieldReflectHandler());
    }

    public static <T> List<T> find(Class type, ReflectHandler<T> reflectHandler) {
        return reflectLoader.find(type, reflectHandler);
    }

    public static Class loadClass(String type) {
        return loadClass(type, Thread.currentThread().getContextClassLoader());
    }

    public static Class loadClass(String type, ClassLoader classLoader) {
        try {
            return classLoader.loadClass(type);
        } catch (ClassNotFoundException e) {
            throw DreamRunTimeException.of("加载类" + type + "失败", e);
        }
    }

    public static Class castClass(Class type) {
        switch (type.getName()) {
            case "byte":
                return Byte.class;
            case "int":
                return Integer.class;
            case "char":
                return Character.class;
            case "short":
                return Short.class;
            case "long":
                return Long.class;
            case "float":
                return Float.class;
            case "double":
                return Double.class;
            case "boolean":
                return Boolean.class;
            default:
                return type;
        }
    }

    public static boolean isBaseClass(Class type) {
        switch (castClass(type).getName()) {
            case "java.lang.Byte":
            case "java.lang.Integer":
            case "java.lang.Character":
            case "java.lang.Short":
            case "java.lang.Long":
            case "java.lang.Float":
            case "java.lang.Double":
            case "java.lang.String":
            case "java.lang.Boolean":
            case "java.lang.Object":
            case "java.util.Date":
            case "java.sql.Date":
                return true;
            default:
                return false;
        }
    }

    public static Class<? extends Collection> getRowType(Class typeClass, Method method) {
        Type genericType = reflectLoader.getGenericType(typeClass, method);
        return getRowType(genericType);
    }

    public static Class<? extends Collection> getRowType(Class typeClass, Field field) {
        Type genericType = reflectLoader.getGenericType(typeClass, field);
        return getRowType(genericType);
    }

    public static Class<? extends Collection> getRowType(Type type) {
        Type rawType;
        if (type instanceof ParameterizedType) {
            ParameterizedType parameterizedType = (ParameterizedType) type;
            rawType = parameterizedType.getRawType();
        } else {
            rawType = type;
        }
        if (rawType instanceof Class) {
            return Collection.class.isAssignableFrom((Class) rawType) ? ((Class) rawType) : null;
        } else {
            return null;
        }
    }

    public static Class<?> getColType(Class typeClass, Method method) {
        Type genericType = reflectLoader.getGenericType(typeClass, method);
        return getColType(genericType);
    }

    public static Class<?> getColType(Class typeClass, Field field) {
        Type genericType = reflectLoader.getGenericType(typeClass, field);
        return getColType(genericType);
    }

    public static Class<?> getColType(Type type) {
        Type rawType;
        if (type instanceof ParameterizedType) {
            ParameterizedType parameterizedType = (ParameterizedType) type;
            rawType = parameterizedType.getRawType();
            if (rawType instanceof Class) {
                Class classType = (Class) rawType;
                if (Collection.class.isAssignableFrom(classType)) {
                    rawType = parameterizedType.getActualTypeArguments()[0];
                }
            }
        } else {
            rawType = type;
        }
        if (rawType instanceof Class) {
            return (Class<?>) rawType;
        } else {
            return Object.class;
        }
    }

    public static Map<String, Object> getAnnotationMap(Annotation annotation) {
        if (annotation == null) {
            throw new DreamRunTimeException("读取注解失败：annotation不能为null");
        }
        Class<? extends Annotation> annotationType = annotation.annotationType();
        Method[] methods = annotationType.getDeclaredMethods();
        Map<String, Object> paramMap = new HashMap<>(4);
        if (!ObjectUtil.isNull(methods)) {
            for (Method method : methods) {
                try {
                    Object value = method.invoke(annotation);
                    paramMap.put(method.getName(), value);
                } catch (Exception e) {
                    throw DreamRunTimeException.of("读取注解" + annotationType.getName() + "的属性" + method.getName() + "失败", e);
                }
            }
        }
        return paramMap;
    }
}
