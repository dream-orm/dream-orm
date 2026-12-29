package com.dream.flex.factory;

import com.dream.antlr.smt.QueryStatement;
import com.dream.flex.def.*;
import com.dream.flex.def.defaults.DefaultQueryDef;

/**
 * 默认 Flex 查询工厂。
 * 各个查询阶段都返回共享 AST 的 {@link DefaultQueryDef}，由通用 FlexMapper 完成编译和执行。
 */
public class DefaultFlexQueryFactory implements FlexQueryFactory {

    @Override
    public SelectDef newSelectDef() {
        return new DefaultQueryDef(this);
    }

    @Override
    public FromDef newFromDef(QueryStatement statement) {
        return new DefaultQueryDef(statement, this);
    }

    @Override
    public WhereDef newWhereDef(QueryStatement statement) {
        return new DefaultQueryDef(statement, this);
    }

    @Override
    public GroupByDef newGroupByDef(QueryStatement statement) {
        return new DefaultQueryDef(statement, this);
    }

    @Override
    public HavingDef newHavingDef(QueryStatement statement) {
        return new DefaultQueryDef(statement, this);
    }

    @Override
    public OrderByDef newOrderByDef(QueryStatement statement) {
        return new DefaultQueryDef(statement, this);
    }

    @Override
    public LimitDef newLimitDef(QueryStatement statement) {
        return new DefaultQueryDef(statement, this);
    }

    @Override
    public UnionDef newUnionDef(QueryStatement statement) {
        return new DefaultQueryDef(statement, this);
    }

    @Override
    public ForUpdateDef newForUpdateDef(QueryStatement statement) {
        return new DefaultQueryDef(statement, this);
    }

    @Override
    public QueryDef newQueryDef(QueryStatement statement) {
        return new DefaultQueryDef(statement, this);
    }
}
