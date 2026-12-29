package com.dream.antlr.smt;

/**
 * LATERAL 派生表。
 */
public class LateralStatement extends Statement {
    private Statement statement;

    public Statement getStatement() {
        return statement;
    }

    public void setStatement(Statement statement) {
        this.statement = statement;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(statement);
    }

    @Override
    public LateralStatement clone() {
        LateralStatement lateralStatement = (LateralStatement) super.clone();
        lateralStatement.setStatement(clone(statement));
        return lateralStatement;
    }
}
