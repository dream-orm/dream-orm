package com.dream.flex.def;

import com.dream.antlr.smt.ForUpdateNoWaitStatement;
import com.dream.antlr.smt.ForUpdateStatement;

/**
 * Flex 查询锁兼容扩展。
 *
 * <p>查询锁不属于 Flex 标准 SQL 核心 API，保留该接口用于兼容已有数据库扩展；
 * 复杂锁定语法建议通过 {@code @Mapper} 的 {@code @Sql} 使用。</p>
 */
public interface ForUpdateDef<Query extends QueryDef> extends QueryDef {

    default Query forUpdate() {
        ForUpdateStatement forUpdateStatement = new ForUpdateStatement();
        statement().setForUpdateStatement(forUpdateStatement);
        return (Query) creatorFactory().newQueryDef(statement());
    }

    default Query forUpdateNoWait() {
        ForUpdateStatement forUpdateStatement = new ForUpdateNoWaitStatement();
        statement().setForUpdateStatement(forUpdateStatement);
        return (Query) creatorFactory().newQueryDef(statement());
    }
}
