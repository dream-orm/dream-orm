package com.dream.template.annotation;

import com.dream.template.validate.Validator;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 校验注解与 Validator 实现之间的绑定元注解。
 * 模板校验流程通过该元注解创建字段上的 Validator，并执行其校验规则。
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.ANNOTATION_TYPE)
public @interface Validated {
    /**
     * 校验的注解类
     *
     * @return 校验的注解类
     */
    Class<? extends Validator> value();
}
