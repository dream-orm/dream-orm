package com.dream.tdengine.statement;

import com.dream.antlr.smt.QueryStatement;

/**
 * TDengine 查询 AST 扩展。
 * 在通用 SELECT 结构上保存 PARTITION BY、窗口表达式和 SLIMIT/SOFFSET，并随查询节点一起克隆。
 */
public class TdQueryStatement extends QueryStatement {

    private TdPartitionStatement partitionBy;

    private TdWindowStatement windnow;

    private TdSLimitStatement slimit;

    @Override
    public int getNameId() {
        return QueryStatement.class.getSimpleName().hashCode();
    }

    public TdPartitionStatement getPartitionBy() {
        return partitionBy;
    }

    public void setPartitionBy(TdPartitionStatement partitionBy) {
        this.partitionBy = partitionBy;
    }

    public TdWindowStatement getWindnow() {
        return windnow;
    }

    public void setWindnow(TdWindowStatement windnow) {
        this.windnow = windnow;
    }

    public TdSLimitStatement getSlimit() {
        return slimit;
    }

    public void setSlimit(TdSLimitStatement slimit) {
        this.slimit = slimit;
    }

    @Override
    public TdQueryStatement clone() {
        TdQueryStatement tdQueryStatement = (TdQueryStatement) super.clone();
        tdQueryStatement.setPartitionBy((TdPartitionStatement) clone(partitionBy));
        tdQueryStatement.setWindnow((TdWindowStatement) clone(windnow));
        tdQueryStatement.setSlimit((TdSLimitStatement) clone(slimit));
        return tdQueryStatement;
    }
}
