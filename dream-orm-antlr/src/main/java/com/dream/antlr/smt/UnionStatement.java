package com.dream.antlr.smt;

/**
 * 集合运算 AST。
 * 保存 UNION、INTERSECT 或 EXCEPT 运算符、ALL 标志及右侧查询。
 */
public class UnionStatement extends Statement {
    private String operator = "UNION";
    private boolean all;
    private Statement left;
    private Statement statement;
    private UnionStatement next;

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

    public Statement getLeft() {
        return left;
    }

    public void setLeft(Statement left) {
        this.left = left;
    }

    public Statement getStatement() {
        return statement;
    }

    public void setStatement(Statement statement) {
        this.statement = statement;
    }

    public UnionStatement getNext() {
        return next;
    }

    public void setNext(UnionStatement next) {
        this.next = next;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(left, statement, next);
    }

    @Override
    public UnionStatement clone() {
        UnionStatement unionStatement = (UnionStatement) super.clone();
        unionStatement.setOperator(operator);
        unionStatement.setAll(all);
        unionStatement.setLeft(clone(left));
        unionStatement.setStatement(clone(statement));
        unionStatement.setNext((UnionStatement) clone(next));
        return unionStatement;
    }
}
