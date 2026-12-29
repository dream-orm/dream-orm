package com.dream.util.reflection.factory;


/**
 * 对象属性的统一读写抽象。
 * 不同实现分别解释 Bean、数组、集合、Map 和标量，使上层无需处理具体目标类型。
 */
public interface ObjectFactory {

    void set(String property, Object value);

    Object get(String property);

    Object getObject();

    /**
     * 判断目标对象是否支持读取指定属性。
     */
    default boolean contains(String property) {
        return false;
    }
}
