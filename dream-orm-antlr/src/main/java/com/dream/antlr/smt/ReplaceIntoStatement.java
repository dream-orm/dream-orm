package com.dream.antlr.smt;

/**
 * REPLACE INTO 语句 AST。
 * 保存 MySQL REPLACE 的修饰符、目标表、列清单、VALUES/SET/SELECT 内容和提示。
 */
public class ReplaceIntoStatement extends Statement {
    private Statement hint;
    private String priority;
    private Statement table;
    private Statement columns;
    private Statement values;
    private Statement setStatement;

    public Statement getTable() {
        return table;
    }

    public void setTable(Statement table) {
        this.table = table;
    }

    public Statement getHint() {
        return hint;
    }

    public void setHint(Statement hint) {
        this.hint = hint;
    }

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public Statement getColumns() {
        return columns;
    }

    public void setColumns(Statement columns) {
        this.columns = columns;
    }

    public Statement getValues() {
        return values;
    }

    public void setValues(Statement values) {
        this.values = values;
    }

    public Statement getSetStatement() {
        return setStatement;
    }

    public void setSetStatement(Statement setStatement) {
        this.setStatement = setStatement;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(hint, table, columns, values, setStatement);
    }

    @Override
    public ReplaceIntoStatement clone() {
        ReplaceIntoStatement insertStatement = (ReplaceIntoStatement) super.clone();
        insertStatement.setHint(clone(hint));
        insertStatement.setPriority(priority);
        insertStatement.setTable(clone(table));
        insertStatement.setColumns(clone(columns));
        insertStatement.setValues(clone(values));
        insertStatement.setSetStatement(clone(setStatement));
        return insertStatement;
    }
}
