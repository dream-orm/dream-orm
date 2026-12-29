package com.dream.antlr.smt;

/**
 * UPDATE 语句 AST。
 * 覆盖多表 JOIN、SET 赋值、WHERE、ORDER BY、LIMIT 及 MySQL LOW_PRIORITY/IGNORE 等修饰符。
 */
public class UpdateStatement extends Statement {
    private Statement hint;
    private boolean lowPriority;
    private boolean ignore;
    private Statement table;
    private Statement joinList;
    private Statement conditionList;
    private Statement where;
    private Statement order;
    private Statement limit;

    public boolean isLowPriority() {
        return lowPriority;
    }

    public void setLowPriority(boolean lowPriority) {
        this.lowPriority = lowPriority;
    }

    public Statement getHint() {
        return hint;
    }

    public void setHint(Statement hint) {
        this.hint = hint;
    }

    public boolean isIgnore() {
        return ignore;
    }

    public void setIgnore(boolean ignore) {
        this.ignore = ignore;
    }

    public Statement getTable() {
        return table;
    }

    public void setTable(Statement table) {
        this.table = table;
    }

    public Statement getJoinList() {
        return joinList;
    }

    public void setJoinList(Statement joinList) {
        this.joinList = joinList;
    }

    public Statement getConditionList() {
        return conditionList;
    }

    public void setConditionList(Statement conditionList) {
        this.conditionList = conditionList;
    }

    public Statement getWhere() {
        return where;
    }

    public void setWhere(Statement where) {
        this.where = where;
    }

    public Statement getOrder() {
        return order;
    }

    public void setOrder(Statement order) {
        this.order = order;
    }

    public Statement getLimit() {
        return limit;
    }

    public void setLimit(Statement limit) {
        this.limit = limit;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(hint, table, joinList, conditionList, where, order, limit);
    }

    @Override
    public UpdateStatement clone() {
        UpdateStatement updateStatement = (UpdateStatement) super.clone();
        updateStatement.setHint(clone(hint));
        updateStatement.setLowPriority(lowPriority);
        updateStatement.setIgnore(ignore);
        updateStatement.setTable(clone(table));
        updateStatement.setJoinList(clone(joinList));
        updateStatement.setConditionList(clone(conditionList));
        updateStatement.setWhere(clone(where));
        updateStatement.setOrder(clone(order));
        updateStatement.setLimit(clone(limit));
        return updateStatement;
    }
}
