package com.dream.boot.share;

import org.springframework.context.annotation.Import;

import javax.sql.DataSource;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Spring 环境启用多数据源路由的入口注解。
 * 通过 {@link ShareSelector} 导入数据源配置，并以 {@link #value()} 指定的 DataSource 类型实例化各分片。
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Import(ShareSelector.class)
public @interface EnableShare {
    Class<? extends DataSource> value();
}
