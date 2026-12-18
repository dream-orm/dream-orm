package com.dream.antlr.smt;

/**
 * 集合运算 AST。
 * 保存 UNION、INTERSECT 或 EXCEPT 运算符、ALL 标志及右侧查询。
 */
public class UnionStatement extends Statement {
    private String operator = "UNION";
    private boolean all;
    private Statement statement;

    public String getOperator() {
        return operator;
    }

    public void setOperator(String operator) {
        this.operator = operator;
    }

    public boolean isAll() {
        return all;
    }

    public void setAll(boolean all) {
        this.all = all;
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
    public UnionStatement clone() {
        UnionStatement unionStatement = (UnionStatement) super.clone();
        unionStatement.setOperator(operator);
        unionStatement.setAll(all);
        unionStatement.setStatement(clone(statement));
        return unionStatement;
    }
}
