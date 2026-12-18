package com.dream.template.annotation;

import com.dream.template.wrap.DefaultWrapper;
import com.dream.template.wrap.Wrapper;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 字段默认值包装注解。
 * 指定字段使用哪个 Wrapper 以及包装时机；是否仅在运行期值为 null 时补默认值由 Wrapper 实现决定。
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Wrap {
    /**
     * 参数修改类
     *
     * @return 参数修改类
     */
    Class<? extends Wrapper> wrapper() default DefaultWrapper.class;

    /**
     * 参数修改时机：插入、更新、插入或更新，默认插入或更新
     *
     * @return 参数修改时机
     */
    WrapType wrapType() default WrapType.INSERT_UPDATE;

    /**
     * 自定义参数
     *
     * @return 自定义参数
     */
    String value() default "";
}
