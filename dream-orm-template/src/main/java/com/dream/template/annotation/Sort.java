package com.dream.template.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 模板查询的固定排序字段注解。
 * 指定排序列和升降序方向，未指定列名时直接使用字段名。
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Sort {
    String column() default "";

    Order value() default Order.ASC;
}
