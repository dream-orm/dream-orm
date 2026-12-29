package com.dream.system.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Mapper 方法 SQL 提供器注解。
 * 指定提供类及方法名，方法可返回 SQL 字符串或 ActionProvider；默认调用与 Mapper 方法同名的方法。
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Provider {
    Class type();

    String method() default "";
}
