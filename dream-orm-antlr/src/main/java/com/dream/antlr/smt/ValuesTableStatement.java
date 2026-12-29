package com.dream.antlr.smt;

/**
 * MySQL VALUES ROW(...), ROW(...) 表值构造器。
 */
public class ValuesTableStatement extends Statement {
    private Statement rows;

    public Statement getRows() {
        return rows;
    }

    public void setRows(Statement rows) {
        this.rows = rows;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(rows);
    }

    @Override
    public ValuesTableStatement clone() {
        ValuesTableStatement valuesTableStatement =
                (ValuesTableStatement) super.clone();
        valuesTableStatement.setRows(clone(rows));
        return valuesTableStatement;
    }
}
