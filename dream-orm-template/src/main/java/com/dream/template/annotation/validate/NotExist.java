package com.dream.template.annotation.validate;

import com.dream.template.annotation.Validated;
import com.dream.template.validate.NotExistValidator;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 数据库唯一性校验注解。
 * 在需要执行该校验的命令中查询指定列，要求当前值不存在；未指定表或列时使用实体映射和字段默认值。
 */
@Validated(NotExistValidator.class)
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface NotExist {
    String table() default "";

    String column() default "";

    String msg();
}
