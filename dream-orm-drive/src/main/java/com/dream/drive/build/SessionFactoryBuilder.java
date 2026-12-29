package com.dream.drive.build;

import com.dream.system.config.Configuration;
import com.dream.system.core.session.SessionFactory;

/**
 * SessionFactory 构建器。
 * 从已装配完成的 Configuration 创建 SessionFactory，便于驱动层替换会话工厂的构建策略。
 */
public interface SessionFactoryBuilder {
    SessionFactory build(Configuration configuration);
}
