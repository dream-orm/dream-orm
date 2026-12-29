package com.dream.boot.autoconfigure;

import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * Spring Boot 的 Dream ORM 配置属性。
 * 以 {@code dream} 为前缀继承驱动层公共属性，并补充表、Mapper 包及多数据源等启动配置。
 */
@ConfigurationProperties(prefix = "dream")
public class DreamProperties extends com.dream.drive.config.DreamProperties {
}
