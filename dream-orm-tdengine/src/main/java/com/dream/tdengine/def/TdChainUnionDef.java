package com.dream.tdengine.def;

import com.dream.antlr.smt.QueryStatement;
import com.dream.flex.def.UnionDef;
import com.dream.flex.factory.FlexQueryFactory;
import com.dream.flex.mapper.FlexMapper;

/**
 * TDengine 链式集合运算阶段，可继续连接 UNION、锁定或通用查询节点。
 */
public class TdChainUnionDef extends AbstractTdChainQueryDef implements UnionDef<TdChainForUpdateDef, TdChainQueryDef> {
    public TdChainUnionDef(QueryStatement queryStatement, FlexQueryFactory flexQueryFactory, FlexMapper flexMapper) {
        super(queryStatement, flexQueryFactory, flexMapper);
    }
}
