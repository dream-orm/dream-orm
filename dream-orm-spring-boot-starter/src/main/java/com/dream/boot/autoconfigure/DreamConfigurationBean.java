package com.dream.boot.autoconfigure;

import com.dream.boot.bean.ConfigurationBean;
import org.springframework.boot.autoconfigure.AutoConfigureAfter;
import org.springframework.boot.autoconfigure.condition.ConditionalOnMissingBean;
import org.springframework.boot.autoconfigure.condition.ConditionalOnSingleCandidate;
import org.springframework.context.annotation.Bean;

import javax.sql.DataSource;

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
