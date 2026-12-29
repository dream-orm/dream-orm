package com.dream.flex.def;

import com.dream.antlr.smt.FromStatement;

/**
 * Flex FROM 表来源声明。
 * 接收主表或子查询并继续追加 JOIN、WHERE、GROUP BY 等子句。
 */
public interface FromDef<
        Where extends WhereDef<Group, Having, OrderBy, Limit, Union, ForUpdate, Query>,
        Group extends GroupByDef<Having, OrderBy, Limit, Union, ForUpdate, Query>,
        Having extends HavingDef<OrderBy, Limit, Union, ForUpdate, Query>,
        OrderBy extends OrderByDef<Limit, Union, ForUpdate, Query>,
        Limit extends LimitDef<Union, ForUpdate, Query>,
        Union extends UnionDef<ForUpdate, Query>,
        ForUpdate extends ForUpdateDef<Query>,
        Query extends QueryDef>
        extends WhereDef<Group, Having, OrderBy, Limit, Union, ForUpdate, Query> {
    default Where from(String table) {
        return from(FunctionDef.table(table));
    }

    default Where from(TableDef tableDef) {
        FromStatement fromStatement = new FromStatement();
        fromStatement.setMainTable(tableDef.getStatement());
        fromStatement.setJoinList(tableDef.getJoinList());
        statement().setFromStatement(fromStatement);
        return (Where) creatorFactory().newWhereDef(statement());
    }
}
