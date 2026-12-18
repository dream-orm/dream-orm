package com.dream.tdengine.def;

import com.dream.antlr.smt.QueryStatement;
import com.dream.flex.def.ForUpdateDef;
import com.dream.flex.factory.FlexQueryFactory;
import com.dream.flex.mapper.FlexMapper;

/**
 * TDengine 查询的 FOR UPDATE 锁定子句阶段。
 */
public class TdChainForUpdateDef extends AbstractTdChainQueryDef implements ForUpdateDef<TdChainQueryDef> {
    public TdChainForUpdateDef(QueryStatement queryStatement, FlexQueryFactory flexQueryFactory, FlexMapper flexMapper) {
        super(queryStatement, flexQueryFactory, flexMapper);
    }
}
