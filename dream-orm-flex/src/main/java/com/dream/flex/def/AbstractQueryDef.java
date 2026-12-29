package com.dream.flex.def;

import com.dream.antlr.smt.QueryStatement;
import com.dream.flex.factory.FlexQueryFactory;

/**
 * Flex 查询链公共基类。
 * 保存各子句阶段共享的查询 AST 与查询工厂，保证链式调用始终修改并返回同一条查询定义。
 */
public abstract class AbstractQueryDef implements QueryDef {
    private QueryStatement statement;
    private FlexQueryFactory creatorFactory;

    public AbstractQueryDef(QueryStatement statement, FlexQueryFactory creatorFactory) {
        this.statement = statement;
        this.creatorFactory = creatorFactory;
    }

    @Override
    public QueryStatement statement() {
        return statement;
    }

    @Override
    public FlexQueryFactory creatorFactory() {
        return creatorFactory;
    }
}
