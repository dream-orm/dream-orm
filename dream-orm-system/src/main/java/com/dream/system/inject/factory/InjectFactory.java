package com.dream.system.inject.factory;

import com.dream.system.config.MethodInfo;
import com.dream.system.inject.Inject;

/**
 * SQL 注入器工厂。
 * 负责维护并按顺序执行一组 {@link Inject}，每次编译 MethodInfo 时依次应用。
 */
public interface InjectFactory {
    void addInjects(Inject... injects);

    void inject(MethodInfo methodInfo);
}
