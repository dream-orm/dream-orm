package com.dream.flex.def;

import com.dream.antlr.smt.ConditionStatement;
import com.dream.antlr.smt.HavingStatement;

/**
 * Flex HAVING 分组过滤声明，用于在分组和聚合后追加过滤条件。
 */
public interface HavingDef<
        OrderBy extends OrderByDef<Limit, Union, ForUpdate, Query>,
        Limit extends LimitDef<Union, ForUpdate, Query>,
        Union extends UnionDef<ForUpdate, Query>,
        ForUpdate extends ForUpdateDef<Query>,
        Query extends QueryDef>
        extends OrderByDef<Limit, Union, ForUpdate, Query> {

    default OrderBy having(ConditionDef conditionDef) {
        ConditionStatement conditionStatement = conditionDef.getStatement();
        if (conditionStatement != null) {
            HavingStatement havingStatement = new HavingStatement();
            havingStatement.setCondition(conditionDef.getStatement());
            statement().setHavingStatement(havingStatement);
        }
        return (OrderBy) creatorFactory().newOrderByDef(statement());
    }
}
