package com.dream.tdengine.def;

import com.dream.antlr.smt.DeleteStatement;
import com.dream.flex.def.DeleteWhereDef;
import com.dream.flex.factory.FlexDeleteFactory;
import com.dream.flex.mapper.FlexMapper;

/**
 * TDengine 链式删除的 WHERE 条件阶段，可继续声明过滤条件并执行删除。
 */
public class TdChainDeleteWhereDef extends AbstractTdChainDeleteDef implements DeleteWhereDef {
    public TdChainDeleteWhereDef(DeleteStatement statement, FlexDeleteFactory creatorFactory, FlexMapper flexMapper) {
        super(statement, creatorFactory, flexMapper);
    }
}
