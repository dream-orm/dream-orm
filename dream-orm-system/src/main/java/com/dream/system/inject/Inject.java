package com.dream.system.inject;

import com.dream.system.config.MethodInfo;

public interface Inject {
    /**
     * 功能扩展核心，对methodInfo进行自定义注入
     *
     * @param methodInfo mapper方法详尽信息
     */
    void inject(MethodInfo methodInfo);

    /**
     * 注入执行顺序，数值越小越先执行。
     * 相同顺序保持注册时的先后关系。
     *
     * @return 执行顺序
     */
    default int order() {
        return 70;
    }
}
