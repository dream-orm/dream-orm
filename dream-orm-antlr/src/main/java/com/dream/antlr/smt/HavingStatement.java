package com.dream.antlr.smt;

/**
 * HAVING 子句 AST，保存聚合结果过滤条件。
 */
public class HavingStatement extends Statement {
    private Statement condition;

    public Statement getCondition() {
        return condition;
    }

    public void setCondition(Statement condition) {
        this.condition = condition;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(condition);
    }

    @Override
    public HavingStatement clone() {
        HavingStatement havingStatement = (HavingStatement) super.clone();
        havingStatement.setCondition(clone(condition));
        return havingStatement;
    }
}
