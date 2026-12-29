package com.dream.antlr.smt;

/**
 * JOIN 子句 AST 基类。
 * 保存连接表、ON/USING 条件、NATURAL 连接标志和 STRAIGHT_JOIN 标志，
 * 内部子类区分内连接、外连接与逗号连接。
 */
public abstract class JoinStatement extends Statement {
    private Statement joinTable;
    private Statement on;
    private Statement using;
    private boolean straightJoin;
    private boolean natural;

    public Statement getJoinTable() {
        return joinTable;
    }

    public void setJoinTable(Statement joinTable) {
        this.joinTable = joinTable;
    }

    public Statement getOn() {
        return on;
    }

    public void setOn(Statement on) {
        this.on = on;
    }

    /**
     * 返回 USING 子句，普通 ON 连接时为空。
     */
    public Statement getUsing() {
        return using;
    }

    /**
     * 设置 USING 子句对应的列清单括号节点。
     */
    public void setUsing(Statement using) {
        this.using = using;
    }

    public boolean isStraightJoin() {
        return straightJoin;
    }

    public void setStraightJoin(boolean straightJoin) {
        this.straightJoin = straightJoin;
    }

    /**
     * 是否为 NATURAL JOIN。
     */
    public boolean isNatural() {
        return natural;
    }

    /**
     * 设置 NATURAL JOIN 标志。
     */
    public void setNatural(boolean natural) {
        this.natural = natural;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(joinTable, on, using);
    }

    @Override
    public JoinStatement clone() {
        JoinStatement joinStatement = (JoinStatement) super.clone();
        joinStatement.setJoinTable(clone(joinTable));
        joinStatement.setOn(clone(on));
        joinStatement.setUsing(clone(using));
        joinStatement.setStraightJoin(straightJoin);
        joinStatement.setNatural(natural);
        return joinStatement;
    }

    /**
     * LEFT JOIN 表连接 AST。
     */
    public static class LeftJoinStatement extends JoinStatement {

    }

    /**
     * RIGHT JOIN 表连接 AST。
     */
    public static class RightJoinStatement extends JoinStatement {

    }

    /**
     * INNER/JOIN 表连接 AST，也承载 STRAIGHT_JOIN 标志。
     */
    public static class InnerJoinStatement extends JoinStatement {

    }

    /**
     * CROSS JOIN 表连接 AST。
     */
    public static class CrossJoinStatement extends JoinStatement {

    }

    /**
     * FULL JOIN 表连接 AST。
     */
    public static class FullJoinStatement extends JoinStatement {

    }

    /**
     * 逗号连接表引用 AST。
     */
    public static class CommaJoinStatement extends JoinStatement {

    }

}
