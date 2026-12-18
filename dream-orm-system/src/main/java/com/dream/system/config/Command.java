package com.dream.system.config;

/**
 * SQL 命令类型。
 * 用于执行器分发、监听器判断、缓存策略以及 MappedStatement 的语句分类。
 */
public enum Command {
    QUERY,
    UPDATE,
    INSERT,
    DELETE,
    CREATE,
    ALTER,
    RENAME,
    TRUNCATE,
    DROP,
    BATCH,
    NONE;
}
