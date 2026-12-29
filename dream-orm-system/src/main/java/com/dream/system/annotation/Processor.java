package com.dream.system.annotation;

import com.dream.system.action.ActionProcessor;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 自定义字段注解与动作处理器的绑定元注解。
 * ActionInject 扫描字段注解上的该元注解，并实例化对应 ActionProcessor 加入执行动作链。
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.ANNOTATION_TYPE)
public @interface Processor {

    Class<? extends ActionProcessor> value();
}
