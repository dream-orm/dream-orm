package com.dream.antlr.smt;


/**
 * 括号表达式 AST。
 * 承载一个子 Statement，并在克隆时同步复制内部结构，用于显式控制 SQL 条件或集合的优先级。
 */
public class BraceStatement extends Statement {
    private Statement statement;

    public BraceStatement() {

    }

    public BraceStatement(Statement statement) {
        setStatement(statement);
    }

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
    public BraceStatement clone() {
        BraceStatement braceStatement = (BraceStatement) super.clone();
        braceStatement.setStatement(clone(statement));
        return braceStatement;
    }
}
