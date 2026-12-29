package com.dream.antlr.smt;

/**
 * GROUP BY 子句 AST。
 * 保存分组表达式及 MySQL WITH ROLLUP 标志。
 */
public class GroupStatement extends Statement {
    private Statement group;
    private boolean rollup;

    public Statement getGroup() {
        return group;
    }

    public void setGroup(Statement group) {
        this.group = group;
    }

    public boolean isRollup() {
        return rollup;
    }

    public void setRollup(boolean rollup) {
        this.rollup = rollup;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(group);
    }

    @Override
    public GroupStatement clone() {
        GroupStatement groupStatement = (GroupStatement) super.clone();
        groupStatement.setGroup(clone(group));
        groupStatement.setRollup(rollup);
        return groupStatement;
    }
}
