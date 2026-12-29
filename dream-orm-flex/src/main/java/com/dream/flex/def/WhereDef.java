package com.dream.flex.def;

import com.dream.antlr.smt.ConditionStatement;
import com.dream.antlr.smt.WhereStatement;

/**
 * Flex WHERE 条件声明。
 * 接收条件表达式并开放 GROUP BY、HAVING、ORDER BY、LIMIT、UNION 和锁定子句。
 */
public interface WhereDef<
        Group extends GroupByDef<Having, OrderBy, Limit, Union, ForUpdate, Query>,
        Having extends HavingDef<OrderBy, Limit, Union, ForUpdate, Query>,
        OrderBy extends OrderByDef<Limit, Union, ForUpdate, Query>,
        Limit extends LimitDef<Union, ForUpdate, Query>,
        Union extends UnionDef<ForUpdate, Query>,
        ForUpdate extends ForUpdateDef<Query>,
        Query extends QueryDef>
        extends GroupByDef<Having, OrderBy, Limit, Union, ForUpdate, Query> {

    default Group where(ConditionDef conditionDef) {
        ConditionStatement conditionStatement = conditionDef.getStatement();
        if (conditionStatement != null) {
            WhereStatement whereStatement = new WhereStatement();
            whereStatement.setStatement(conditionDef.getStatement());
            statement().setWhereStatement(whereStatement);
        }
        return (Group) creatorFactory().newGroupByDef(statement());
    }
}
