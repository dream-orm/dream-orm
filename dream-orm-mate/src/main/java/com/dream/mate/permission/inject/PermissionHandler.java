package com.dream.mate.permission.inject;

import com.dream.antlr.sql.ToSQL;
import com.dream.system.config.MethodInfo;

/**
 * 数据权限策略回调。
 * 针对具体 Mapper 方法和表判断是否启用权限过滤，并返回与当前数据库方言兼容的条件 SQL。
 */
public interface PermissionHandler {

    /**
     * 判断是否应用数据权限
     *
     * @param methodInfo mapper方法详尽信息
     * @param table      主表
     * @return
     */
    boolean isPermissionInject(MethodInfo methodInfo, String table);

    /**
     * 获取数据权限SQL
     *
     * @param table 主表名称
     * @param alias 主表别名
     * @param toSQL 翻译目标SQL的方言
     * @return 条件SQL
     */
    String getPermission(String table, String alias, ToSQL toSQL);
}
