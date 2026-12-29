package com.dream.tdengine.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;
import java.sql.Types;

/**
 * TDengine 子表标签字段注解。
 * 标记实体字段属于超级表 TAGS，可指定数据库标签名及 JDBC 类型，未指定名称时按字段名转换为下划线形式。
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Tag {
    /**
     * 对应的数据库表标签字段名称
     *
     * @return
     */
    String value() default "";

    /**
     * 对应的数据库表标签字段类型
     *
     * @return
     */
    int jdbcType() default Types.NULL;
}
