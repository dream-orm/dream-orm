package com.dream.antlr.smt;

/**
 * {@code @函数(参数...)} AST 节点。
 * 保存函数名和参数表达式，由 Invoker 在编译阶段求值并替换为实际 SQL 或子 AST。
 */
public class InvokerStatement extends Statement {
    private String function;
    private Statement paramStatement;

    public String getFunction() {
        return function;
    }

    public void setFunction(String function) {
        this.function = function;
    }

    public Statement getParamStatement() {
        return paramStatement;
    }

    public void setParamStatement(Statement paramStatement) {
        this.paramStatement = paramStatement;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return false;
    }

    @Override
    public InvokerStatement clone() {
        InvokerStatement invokerStatement = (InvokerStatement) super.clone();
        invokerStatement.setFunction(function);
        invokerStatement.setParamStatement(clone(paramStatement));
        return invokerStatement;
    }
}
