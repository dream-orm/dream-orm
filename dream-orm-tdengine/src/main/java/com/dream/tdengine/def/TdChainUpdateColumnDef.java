package com.dream.tdengine.def;

import com.dream.antlr.smt.UpdateStatement;
import com.dream.flex.def.UpdateColumnDef;
import com.dream.flex.factory.FlexUpdateFactory;
import com.dream.flex.mapper.FlexMapper;

/**
 * TDengine 链式更新的 SET 字段阶段，可继续设置字段并声明 WHERE 条件。
 */
public class TdChainUpdateColumnDef extends AbstractTdChainUpdateDef implements UpdateColumnDef<TdChainUpdateColumnDef, TdChainUpdateDef> {
    public TdChainUpdateColumnDef(UpdateStatement statement, FlexUpdateFactory creatorFactory, FlexMapper flexMapper) {
        super(statement, creatorFactory, flexMapper);
    }
}
