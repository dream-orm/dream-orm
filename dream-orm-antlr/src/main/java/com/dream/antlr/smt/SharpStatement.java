package com.dream.antlr.smt;

/**
 * 井号前缀表达式的通用包装 AST。
 * 保存单个子 Statement 并支持深克隆，作为专有或扩展语法的结构占位。
 */
public class SharpStatement extends Statement {
    protected Statement statement;

    public SharpStatement() {
    }

    public SharpStatement(Statement statement) {
        this.statement = statement;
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
    public SharpStatement clone() {
        SharpStatement sharpStatement = (SharpStatement) super.clone();
        sharpStatement.setStatement(clone(statement));
        return sharpStatement;
    }
}
