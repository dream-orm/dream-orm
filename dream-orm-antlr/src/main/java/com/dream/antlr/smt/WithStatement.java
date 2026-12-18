package com.dream.antlr.smt;

/**
 * WITH CTE 语句 AST。
 * 保存 RECURSIVE 标志、CTE 定义列表以及跟随 CTE 的查询或 DML 主体。
 */
public class WithStatement extends Statement {
    private boolean recursive;
    private Statement aliasStatement;
    private Statement statement;

    public boolean isRecursive() {
        return recursive;
    }

    public void setRecursive(boolean recursive) {
        this.recursive = recursive;
    }

    public Statement getAliasStatement() {
        return aliasStatement;
    }

    public void setAliasStatement(Statement aliasStatement) {
        this.aliasStatement = aliasStatement;
    }

    public Statement getStatement() {
        return statement;
    }

    public void setStatement(Statement statement) {
        this.statement = statement;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(aliasStatement, statement);
    }

    @Override
    public WithStatement clone() {
        WithStatement withStatement = (WithStatement) super.clone();
        withStatement.setRecursive(recursive);
        withStatement.setAliasStatement(clone(aliasStatement));
        withStatement.setStatement(clone(statement));
        return withStatement;
    }

    /**
     * 单个 CTE 定义 AST。
     * 保存 CTE 名称、可选列清单和定义查询。
     */
    public static class WithAliasStatement extends Statement {
        private Statement aliasStatement;
        private Statement columns;
        private Statement statement;

        public Statement getAliasStatement() {
            return aliasStatement;
        }

        public void setAliasStatement(Statement aliasStatement) {
            this.aliasStatement = aliasStatement;
        }

        public Statement getColumns() {
            return columns;
        }

        public void setColumns(Statement columns) {
            this.columns = columns;
        }

        public Statement getStatement() {
            return statement;
        }

        public void setStatement(Statement statement) {
            this.statement = statement;
        }

        @Override
        protected Boolean isNeedInnerCache() {
            return isNeedInnerCache(aliasStatement, columns, statement);
        }

        @Override
        public WithAliasStatement clone() {
            WithAliasStatement withAliasStatement = (WithAliasStatement) super.clone();
            withAliasStatement.setAliasStatement(clone(aliasStatement));
            withAliasStatement.setColumns(clone(columns));
            withAliasStatement.setStatement(clone(statement));
            return withAliasStatement;
        }

    }
}
