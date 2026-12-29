package com.dream.system.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Mapper 方法参数名称注解。
 * 为编译期参数路径绑定显式名称，覆盖未提供 {@code -parameters} 调试信息时的反射参数名。
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.PARAMETER)
public @interface Param {
    /**
     * 指定参数名称
     *
     * @return
     */
    String value();
}
