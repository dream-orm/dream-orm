package com.dream.flex.def;

import com.dream.antlr.smt.QueryStatement;
import com.dream.antlr.smt.UnionStatement;

/**
 * Flex 集合运算链构建辅助类。
 */
final class FlexSetOperationSupport {

    private FlexSetOperationSupport() {
    }

    static void append(
            QueryStatement queryStatement,
            String operator,
            boolean all,
            QueryDef queryDef
    ) {
        UnionStatement next = new UnionStatement();
        next.setOperator(operator);
        next.setAll(all);
        next.setStatement(queryDef.flexStatement());
        UnionStatement current = queryStatement.getUnionStatement();
        if (current == null) {
            queryStatement.setUnionStatement(next);
            return;
        }
        while (current.getNext() != null) {
            current = current.getNext();
        }
        current.setNext(next);
    }
}
