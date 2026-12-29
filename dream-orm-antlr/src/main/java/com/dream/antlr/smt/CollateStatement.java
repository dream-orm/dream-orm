package com.dream.antlr.smt;

/**
 * MySQL COLLATE 排序规则子句。
 */
public class CollateStatement extends Statement {
    private Statement statement;
    private Statement collation;

    public Statement getStatement() {
        return statement;
    }

    public void setStatement(Statement statement) {
        this.statement = statement;
    }

    public Statement getCollation() {
        return collation;
    }

    public void setCollation(Statement collation) {
        this.collation = collation;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(statement, collation);
    }

    @Override
    public CollateStatement clone() {
        CollateStatement collateStatement = (CollateStatement) super.clone();
        collateStatement.setStatement(clone(statement));
        collateStatement.setCollation(clone(collation));
        return collateStatement;
    }
}
