package com.dream.flex.def.defaults;

import com.dream.antlr.smt.QueryStatement;
import com.dream.flex.def.*;
import com.dream.flex.factory.FlexQueryFactory;

/**
 * 默认 Flex 查询链节点。
 * 同时实现所有查询子句接口，使通用工厂可以用同一类型表达 SELECT、FROM、WHERE、排序、分页和集合运算。
 */
public class DefaultQueryDef extends AbstractQueryDef implements SelectDef, FromDef, WhereDef, GroupByDef, HavingDef, OrderByDef, LimitDef, UnionDef, ForUpdateDef, QueryDef {

    public DefaultQueryDef(FlexQueryFactory creatorFactory) {
        this(new QueryStatement(), creatorFactory);
    }

    public DefaultQueryDef(QueryStatement statement, FlexQueryFactory creatorFactory) {
        super(statement, creatorFactory);
    }
}
