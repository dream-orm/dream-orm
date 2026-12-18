package com.dream.system.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Mapper 方法 SQL 声明注解。
 * 直接提供待解析 SQL，并可设置仅作用于查询语句的执行超时时间。
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.METHOD)
public @interface Sql {
    /**
     * 接口方法对应的SQL语句
     *
     * @return
     */
    String value();

    /**
     * 超时时长，只应用于查询
     *
     * @return
     */
    int timeOut() default 0;
}
