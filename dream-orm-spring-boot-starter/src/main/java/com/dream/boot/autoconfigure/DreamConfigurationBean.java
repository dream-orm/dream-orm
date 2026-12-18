package com.dream.boot.autoconfigure;

import com.dream.boot.bean.ConfigurationBean;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnSingleCandidate;
import org.springframework.context.annotation.Bean;

import javax.sql.DataSource;

/**
 * Spring Boot 下 Configuration 扫描器的自动注册入口。
 * 仅当容器中存在唯一 DataSource 时启用，并负责在数据源自动配置完成后发布 {@link ConfigurationBean}。
 */
@org.springframework.context.annotation.Configuration
@ConditionalOnSingleCandidate(DataSource.class)
@AutoConfigureAfter(name = {
        "org.springframework.boot.autoconfigure.jdbc.DataSourceAutoConfiguration",
        "org.springframework.boot.jdbc.autoconfigure.DataSourceAutoConfiguration"
})
public class DreamConfigurationBean {

    /**
     * 配置类创建
     *
     * @return
     */
    @Bean
    @ConditionalOnMissingBean
    public static ConfigurationBean configurationBean() {
        return new ConfigurationBean();
    }
}
