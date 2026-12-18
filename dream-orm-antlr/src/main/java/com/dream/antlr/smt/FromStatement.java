package com.dream.antlr.smt;

/**
 * FROM 子句 AST。
 * 保存主表引用和后续 JOIN 链，供解析器、表扫描器及方言翻译器统一访问。
 */
public class FromStatement extends Statement {
    private Statement mainTable;
    private Statement joinList;

    public Statement getMainTable() {
        return mainTable;
    }

    public void setMainTable(Statement mainTable) {
        this.mainTable = mainTable;
    }

    public Statement getJoinList() {
        return joinList;
    }

    public void setJoinList(Statement joinList) {
        this.joinList = joinList;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(mainTable, joinList);
    }

    @Override
    public FromStatement clone() {
        FromStatement fromStatement = (FromStatement) super.clone();
        fromStatement.setMainTable(clone(mainTable));
        fromStatement.setJoinList(clone(joinList));
        return fromStatement;
    }
}
