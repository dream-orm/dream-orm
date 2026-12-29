package com.dream.flex.annotation;

import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * 启用 Flex 表定义类生成器的类型注解。
 * 编译期处理器读取类后缀和输出目录，为标注类型生成可供链式查询直接引用的 Def 类。
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
public @interface EnableFlexAPT {
    /**
     * 生成apt类的后缀
     *
     * @return
     */
    String classSuffix() default "Def";

    /**
     * 生成类所在目录
     * 支持./、../和/
     *
     * @return
     */
    String dir() default "../def";
}
