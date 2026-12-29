package com.dream.solon.share;


import org.noear.solon.annotation.Import;

import javax.sql.DataSource;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

/**
 * Solon 环境启用多数据源路由的入口注解。
 * 导入 {@link DataSourceConfiguration}，并以 {@link #value()} 指定的 DataSource 类型实例化各分片。
 */
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.TYPE)
@Import(DataSourceConfiguration.class)
public @interface EnableShare {
    Class<? extends DataSource> value();
}
