package com.dream.antlr.smt;

/**
 * 别名语法节点。
 * 可用于列、表或派生表，并保存显式 AS、别名以及派生表可选的列别名清单。
 */
public class AliasStatement extends Statement {
    private boolean showAlias;
    private Statement column;
    private Statement alias;
    private Statement columns;

    public boolean isShowAlias() {
        return showAlias;
    }

    public void setShowAlias(boolean showAlias) {
        this.showAlias = showAlias;
    }

    public Statement getColumn() {
        return column;
    }

    public void setColumn(Statement column) {
        this.column = column;
    }

    public Statement getAlias() {
        return alias;
    }

    public void setAlias(Statement alias) {
        this.alias = alias;
    }

    public Statement getColumns() {
        return columns;
    }

    public void setColumns(Statement columns) {
        this.columns = columns;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(column, alias, columns);
    }

    @Override
    public AliasStatement clone() {
        AliasStatement aliasStatement = (AliasStatement) super.clone();
        aliasStatement.showAlias = showAlias;
        aliasStatement.setColumn(clone(column));
        aliasStatement.setAlias(clone(alias));
        aliasStatement.setColumns(clone(columns));
        return aliasStatement;
    }
}
