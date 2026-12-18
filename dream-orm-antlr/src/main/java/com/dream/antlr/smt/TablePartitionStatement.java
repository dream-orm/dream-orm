package com.dream.antlr.smt;

/**
 * 表分区选择：table PARTITION (p0,p1)。
 */
public class TablePartitionStatement extends Statement {
    private Statement table;
    private Statement partitions;

    public Statement getTable() {
        return table;
    }

    public void setTable(Statement table) {
        this.table = table;
    }

    public Statement getPartitions() {
        return partitions;
    }

    public void setPartitions(Statement partitions) {
        this.partitions = partitions;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(table, partitions);
    }

    @Override
    public TablePartitionStatement clone() {
        TablePartitionStatement tablePartitionStatement =
                (TablePartitionStatement) super.clone();
        tablePartitionStatement.setTable(clone(table));
        tablePartitionStatement.setPartitions(clone(partitions));
        return tablePartitionStatement;
    }
}
