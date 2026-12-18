package com.dream.tdengine.def;

import com.dream.antlr.smt.DeleteStatement;
import com.dream.flex.def.DeleteTableDef;
import com.dream.flex.factory.FlexDeleteFactory;
import com.dream.flex.mapper.FlexMapper;

/**
 * TDengine 链式删除的目标表阶段。
 * 调用 {@code delete(table)} 后进入可声明 WHERE 条件的链式节点。
 */
public class TdChainDeleteTableDef extends AbstractTdChainDeleteDef implements DeleteTableDef<TdChainDeleteWhereDef> {
    public TdChainDeleteTableDef(FlexDeleteFactory creatorFactory, FlexMapper flexMapper) {
        super(new DeleteStatement(), creatorFactory, flexMapper);
    }
}
