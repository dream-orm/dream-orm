package com.dream.antlr.smt;

/**
 * WHERE 子句 AST，包装查询、更新或删除语句的过滤条件。
 */
public class WhereStatement extends Statement {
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
    public WhereStatement clone() {
        WhereStatement whereStatement = (WhereStatement) super.clone();
        whereStatement.setStatement(clone(statement));
        return whereStatement;
    }
}
