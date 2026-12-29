package com.dream.system.annotation;

import com.dream.system.action.FetchActionProcessor;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 字段关联查询注解。
 * 对查询结果的每一行执行指定 SQL，并把结果写入当前字段；{@code reuse=true} 时会复用按字段编译的查询结构。
 */
@Processor(FetchActionProcessor.class)
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Fetch {
    /**
     * 自定义sql满足复杂开发
     *
     * @return sql语句
     */
    String value();

    /**
     * 复用第一次编译的MethodInfo，提高速度，查询条件含有@rm_empty，@rm_null，@between，@foreach等需要动态计算的条件时，则必须设置成false
     *
     * @return 是否复用第一次编译的MethodInfo
     */
    boolean reuse() default true;
}
