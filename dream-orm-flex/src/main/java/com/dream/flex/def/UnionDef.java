package com.dream.flex.def;

/**
 * Flex 标准集合运算声明，用于追加 UNION、INTERSECT、EXCEPT
 * 及其 ALL 形式。多次调用会按声明顺序追加到集合运算链。
 */
public interface UnionDef<
        ForUpdate extends ForUpdateDef<Query>,
        Query extends QueryDef>
        extends ForUpdateDef<Query> {

    default UnionDef<ForUpdate, Query> union(QueryDef queryDef) {
        return setOperation("UNION", false, queryDef);
    }

    default UnionDef<ForUpdate, Query> unionAll(QueryDef queryDef) {
        return setOperation("UNION", true, queryDef);
    }

    default UnionDef<ForUpdate, Query> intersect(QueryDef queryDef) {
        return setOperation("INTERSECT", false, queryDef);
    }

    default UnionDef<ForUpdate, Query> intersectAll(QueryDef queryDef) {
        return setOperation("INTERSECT", true, queryDef);
    }

    default UnionDef<ForUpdate, Query> except(QueryDef queryDef) {
        return setOperation("EXCEPT", false, queryDef);
    }

    default UnionDef<ForUpdate, Query> exceptAll(QueryDef queryDef) {
        return setOperation("EXCEPT", true, queryDef);
    }

    default UnionDef<ForUpdate, Query> setOperation(
            String operator,
            boolean all,
            QueryDef queryDef
    ) {
        FlexSetOperationSupport.append(
                statement(),
                operator,
                all,
                queryDef
        );
        return this;
    }
}
