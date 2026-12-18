package com.dream.antlr.smt;

/**
 * MySQL 全文检索表达式：MATCH(columns) AGAINST(expr modifier)。
 */
public class MatchStatement extends Statement {
    private Statement columns;
    private Statement against;
    private String modifier;

    public Statement getColumns() {
        return columns;
    }

    public void setColumns(Statement columns) {
        this.columns = columns;
    }

    public Statement getAgainst() {
        return against;
    }

    public void setAgainst(Statement against) {
        this.against = against;
    }

    public String getModifier() {
        return modifier;
    }

    public void setModifier(String modifier) {
        this.modifier = modifier;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(columns, against);
    }

    @Override
    public MatchStatement clone() {
        MatchStatement matchStatement = (MatchStatement) super.clone();
        matchStatement.setColumns(clone(columns));
        matchStatement.setAgainst(clone(against));
        matchStatement.setModifier(modifier);
        return matchStatement;
    }
}
