package com.dream.tdengine.def;

import com.dream.antlr.smt.QueryStatement;
import com.dream.flex.def.ColumnDef;
import com.dream.flex.def.WhereDef;
import com.dream.flex.factory.FlexQueryFactory;
import com.dream.flex.mapper.FlexMapper;

/**
 * TDengine 链式查询的 WHERE 阶段。
 * 在普通过滤之后提供 PARTITION BY、INTERVAL、会话/状态窗口和 SLIMIT 等时序查询扩展入口。
 */
public class TdChainWhereDef extends AbstractTdChainQueryDef implements WhereDef<TdChainGroupByDef, TdChainHavingDef, TdChainOrderByDef, TdChainLimitDef, TdChainUnionDef, TdChainForUpdateDef, TdChainQueryDef> {
    public TdChainWhereDef(QueryStatement queryStatement, FlexQueryFactory flexQueryFactory, FlexMapper flexMapper) {
        super(queryStatement, flexQueryFactory, flexMapper);
    }

    @Override
    public TdChainGroupByDef partitionBy(String... columns) {
        return super.partitionBy(columns);
    }

    @Override
    public TdChainGroupByDef partitionBy(ColumnDef... columnDefs) {
        return super.partitionBy(columnDefs);
    }

    @Override
    public TdChainSlidingDef interval(String intervalVal) {
        return super.interval(intervalVal);
    }

    @Override
    public TdChainSlidingDef interval(String intervalVal, String intervalOffset) {
        return super.interval(intervalVal, intervalOffset);
    }

    @Override
    public TdChainOrderByDef state_window(String col) {
        return super.state_window(col);
    }

    @Override
    public TdChainOrderByDef state_window(ColumnDef columnDef) {
        return super.state_window(columnDef);
    }

    @Override
    public TdChainOrderByDef session(String tsCol, String tsVol) {
        return super.session(tsCol, tsVol);
    }

    @Override
    public TdChainOrderByDef session(ColumnDef columnDef, String tsVol) {
        return super.session(columnDef, tsVol);
    }

    @Override
    public TdChainLimitDef sLimit(Integer offset, Integer rows) {
        return super.sLimit(offset, rows);
    }

    @Override
    public TdChainLimitDef sOffset(Integer offset, Integer rows) {
        return super.sOffset(offset, rows);
    }
}
