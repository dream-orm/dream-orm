package com.dream.tdengine.def;

import com.dream.flex.def.SelectDef;
import com.dream.flex.factory.FlexQueryFactory;
import com.dream.flex.mapper.FlexMapper;
import com.dream.tdengine.statement.TdQueryStatement;

/**
 * TDengine 链式查询的起始 SELECT 阶段。
 * 从空的 {@link TdQueryStatement} 开始建立查询字段、DISTINCT 和后续 FROM 链。
 */
public class TdChainSelectDef extends AbstractTdChainQueryDef implements SelectDef<TdChainFromDef, TdChainWhereDef, TdChainGroupByDef, TdChainHavingDef, TdChainOrderByDef, TdChainLimitDef, TdChainUnionDef, TdChainForUpdateDef, TdChainQueryDef> {
    public TdChainSelectDef(FlexQueryFactory flexQueryFactory, FlexMapper flexMapper) {
        super(new TdQueryStatement(), flexQueryFactory, flexMapper);
    }
}
