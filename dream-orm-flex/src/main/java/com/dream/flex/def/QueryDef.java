package com.dream.flex.def;

import com.dream.antlr.smt.QueryStatement;
import com.dream.antlr.smt.Statement;
import com.dream.flex.factory.FlexQueryFactory;

/**
 * Flex 查询语句公共接口。
 * 将链式构建的查询定义暴露为可编译的 Statement。
 */
public interface QueryDef {
    FlexQueryFactory creatorFactory();

    QueryStatement statement();

    /**
     * 返回可供 Flex 执行或作为子查询嵌入的完整 Statement。
     *
     * <p>普通查询直接返回 QueryStatement；带 WITH 的查询返回包含 CTE
     * 前缀的 WithStatement。该方法用于保证 CTE 子查询不会在嵌套时丢失。</p>
     */
    default Statement flexStatement() {
        return statement();
    }
}
