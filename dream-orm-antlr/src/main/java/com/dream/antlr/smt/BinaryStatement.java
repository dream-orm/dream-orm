package com.dream.antlr.smt;

/**
 * MySQL BINARY 前缀运算符。
 */
public class BinaryStatement extends Statement {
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
    public BinaryStatement clone() {
        BinaryStatement binaryStatement = (BinaryStatement) super.clone();
        binaryStatement.setStatement(clone(statement));
        return binaryStatement;
    }
}
