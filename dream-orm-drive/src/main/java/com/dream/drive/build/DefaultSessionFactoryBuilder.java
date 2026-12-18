package com.dream.drive.build;

import com.dream.system.config.Configuration;
import com.dream.system.core.session.DefaultSessionFactory;
import com.dream.system.core.session.SessionFactory;

/**
 * 默认 SessionFactory 构建器。
 * 直接创建 {@link DefaultSessionFactory}；具体的执行器链和事务边界在每次打开 Session 时由该工厂组装。
 */
public class DefaultSessionFactoryBuilder implements SessionFactoryBuilder {
    @Override
    public SessionFactory build(Configuration configuration) {
        return new DefaultSessionFactory(configuration);
    }
}
