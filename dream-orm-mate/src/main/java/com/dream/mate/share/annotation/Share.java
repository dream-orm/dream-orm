package com.dream.mate.share.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 多数据源路由注解。
 * 可声明在 Mapper 类型或方法上，指定调用期间使用的数据源名称；方法级声明优先于类型级声明。
 */
@Retention(RetentionPolicy.RUNTIME)
@Target({ElementType.TYPE, ElementType.METHOD})
public @interface Share {
    /**
     * 选择使用的多数据源
     *
     * @return 数据源名称
     */
    String value();
}
