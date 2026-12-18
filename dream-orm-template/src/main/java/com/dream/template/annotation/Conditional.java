package com.dream.template.annotation;

import com.dream.template.condition.Condition;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 模板查询的条件字段注解。
 * 指定字段采用比较策略、是否过滤空值以及与其他条件使用 OR 还是 AND 组合，未指定列名时使用字段名。
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Conditional {

    /**
     * 指定字段名，为空则自动指定
     *
     * @return
     */
    String column() default "";

    /**
     * 是否空过滤
     *
     * @return
     */
    boolean nullFlag() default true;

    /**
     * 是否用or
     *
     * @return
     */
    boolean or() default false;

    /**
     * 条件
     *
     * @return
     */
    Class<? extends Condition> value();
}
