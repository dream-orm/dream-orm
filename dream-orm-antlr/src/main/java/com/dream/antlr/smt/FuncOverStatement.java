package com.dream.antlr.smt;

/**
 * 窗口函数表达式 AST。
 * 组合函数调用与 OVER 子句，保留分区、排序、窗口帧等分析函数必需的上下文。
 */
public class FuncOverStatement extends Statement {
    private Statement functionStatement;
    private Statement overStatement;

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(functionStatement, overStatement);
    }

    public Statement getFunctionStatement() {
        return functionStatement;
    }

    public void setFunctionStatement(Statement functionStatement) {
        this.functionStatement = functionStatement;
    }

    public Statement getOverStatement() {
        return overStatement;
    }

    public void setOverStatement(Statement overStatement) {
        this.overStatement = overStatement;
    }

    @Override
    public Statement clone() {
        FuncOverStatement funcOverStatement = (FuncOverStatement) super.clone();
        funcOverStatement.setFunctionStatement(clone(functionStatement));
        funcOverStatement.setOverStatement(clone(overStatement));
        return funcOverStatement;
    }
}
