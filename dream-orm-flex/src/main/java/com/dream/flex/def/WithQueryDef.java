package com.dream.flex.def;

import com.dream.antlr.smt.QueryStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.WithStatement;
import com.dream.flex.factory.FlexQueryFactory;

/**
 * Flex CTE 查询定义。
 *
 * <p>{@link #statement()} 保留主查询的 QueryStatement 以兼容原有查询 API，
 * {@link #flexStatement()} 返回带 WITH 前缀的完整 Statement，供执行器、
 * 子查询和集合运算使用。</p>
 */
public final class WithQueryDef implements QueryDef {
    private final WithStatement withStatement;
    private final QueryStatement queryStatement;
    private final FlexQueryFactory creatorFactory;

    public WithQueryDef(
            WithStatement withStatement,
            QueryStatement queryStatement,
            FlexQueryFactory creatorFactory
    ) {
        this.withStatement = withStatement;
        this.queryStatement = queryStatement;
        this.creatorFactory = creatorFactory;
    }

    @Override
    public FlexQueryFactory creatorFactory() {
        return creatorFactory;
    }

    @Override
    public QueryStatement statement() {
        return queryStatement;
    }

    @Override
    public Statement flexStatement() {
        return withStatement;
    }

    public WithStatement withStatement() {
        return withStatement;
    }
}
