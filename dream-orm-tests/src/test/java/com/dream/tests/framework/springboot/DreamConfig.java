package com.dream.tests.framework.springboot;

import com.dream.boot.bean.ConfigurationBean;
import com.dream.jdbc.mapper.DefaultJdbcMapper;
import com.dream.jdbc.mapper.JdbcMapper;
import com.dream.system.config.MappedStatement;
import com.dream.system.core.listener.Listener;
import com.dream.system.core.session.Session;
import com.dream.system.inject.Inject;
import com.dream.template.sequence.AutoIncrementSequence;
import com.dream.template.sequence.Sequence;
import com.dream.tests.fixtures.db.Account;
import com.zaxxer.hikari.HikariDataSource;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.context.annotation.Primary;

import java.util.Collections;
import java.util.List;

@Configuration
public class DreamConfig {

    @Bean
    public static ConfigurationBean configurationBean() {
        String packageName = Account.class.getPackage().getName();
        List<String> packages = Collections.singletonList(packageName);
        return new ConfigurationBean(packages, packages);
    }

    @Primary
    @Bean(name = "dataSource")
    @ConfigurationProperties(prefix = "spring.datasource.master")
    public HikariDataSource dataSource() {
        return new HikariDataSource();
    }

    @Bean
    public Sequence sequence() {
        return new SmokeSequence();
    }

    @Bean
    public Inject[] injects() {
        return new Inject[0];
    }

    @Bean
    public Listener[] listeners() {
        return new Listener[]{new NoopListener()};
    }

    @Bean
    public JdbcMapper jdbcMapper(Session session) {
        return new DefaultJdbcMapper(session);
    }

    public static class SmokeSequence extends AutoIncrementSequence {
    }

    public static class NoopListener implements Listener {
        @Override
        public void before(MappedStatement mappedStatement, Session session) {
        }

        @Override
        public void afterReturn(Object result, MappedStatement mappedStatement, Session session) {
        }

        @Override
        public void exception(Throwable e, MappedStatement mappedStatement, Session session) {
        }
    }
}
