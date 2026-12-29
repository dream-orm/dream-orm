package com.dream.antlr.smt;

/**
 * DELETE 语句 AST。
 * 保存单表或多表删除目标、FROM/USING 表引用、修饰符、条件、排序和分页信息。
 */
public class DeleteStatement extends Statement {
    private Statement hint;
    private boolean lowPriority;
    private boolean quick;
    private boolean ignore;
    private Statement table;
    private Statement targetList;
    private Statement tableReferences;
    private boolean usingSyntax;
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

    public boolean isQuick() {
        return quick;
    }

    public void setQuick(boolean quick) {
        this.quick = quick;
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

    public Statement getTargetList() {
        return targetList;
    }

    public void setTargetList(Statement targetList) {
        this.targetList = targetList;
    }

    public Statement getTableReferences() {
        return tableReferences;
    }

    public void setTableReferences(Statement tableReferences) {
        this.tableReferences = tableReferences;
    }

    public boolean isUsingSyntax() {
        return usingSyntax;
    }

    public void setUsingSyntax(boolean usingSyntax) {
        this.usingSyntax = usingSyntax;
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
        return isNeedInnerCache(
                hint,
                table,
                targetList,
                tableReferences,
                where,
                order,
                limit
        );
    }

    @Override
    public DeleteStatement clone() {
        DeleteStatement deleteStatement = (DeleteStatement) super.clone();
        deleteStatement.setHint(clone(hint));
        deleteStatement.setLowPriority(lowPriority);
        deleteStatement.setQuick(quick);
        deleteStatement.setIgnore(ignore);
        deleteStatement.setTable(clone(table));
        deleteStatement.setTargetList(clone(targetList));
        deleteStatement.setTableReferences(clone(tableReferences));
        deleteStatement.setUsingSyntax(usingSyntax);
        deleteStatement.setWhere(clone(where));
        deleteStatement.setOrder(clone(order));
        deleteStatement.setLimit(clone(limit));
        return deleteStatement;
    }
}
