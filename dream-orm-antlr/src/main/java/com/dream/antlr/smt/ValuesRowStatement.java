package com.dream.antlr.smt;

/**
 * 表值构造器中的单行 ROW(...)。
 */
public class ValuesRowStatement extends Statement {
    private Statement values;

    public Statement getValues() {
        return values;
    }

    public void setValues(Statement values) {
        this.values = values;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(values);
    }

    @Override
    public ValuesRowStatement clone() {
        ValuesRowStatement valuesRowStatement =
                (ValuesRowStatement) super.clone();
        valuesRowStatement.setValues(clone(values));
        return valuesRowStatement;
    }
}
