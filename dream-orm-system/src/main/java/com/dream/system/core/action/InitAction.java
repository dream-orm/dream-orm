package com.dream.system.core.action;

import com.dream.system.config.MappedStatement;
import com.dream.system.core.session.Session;

/**
 * SQL 执行前置动作。
 * 在实际执行数据库语句前运行，可用于补充参数、上下文或分页信息。
 */
public interface InitAction {
    /**
     * sql执行前行为
     *
     * @param mappedStatement 编译后的接口方法详尽信息
     * @param session         SQL操作会话
     */
    void init(MappedStatement mappedStatement, Session session);
}
