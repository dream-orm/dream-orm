package com.dream.tdengine.factory;

import com.dream.antlr.smt.InsertStatement;
import com.dream.flex.factory.FlexInsertFactory;
import com.dream.flex.mapper.FlexMapper;
import com.dream.tdengine.def.TdChainInsertDef;
import com.dream.tdengine.def.TdChainInsertIntoColumnsDef;
import com.dream.tdengine.def.TdChainInsertIntoTableDef;
import com.dream.tdengine.def.TdChainInsertIntoValuesDef;

/**
 * TDengine 链式插入工厂。
 * 创建 INSERT 目标表、列、VALUES 和最终执行节点，并在整条链中传递执行用 {@link FlexMapper}。
 */
public class TdChainFlexInsertFactory implements FlexInsertFactory<TdChainInsertIntoTableDef, TdChainInsertIntoColumnsDef, TdChainInsertIntoValuesDef, TdChainInsertDef> {
    private FlexMapper flexMapper;

    public TdChainFlexInsertFactory(FlexMapper flexMapper) {
        this.flexMapper = flexMapper;
    }

    @Override
    public TdChainInsertDef newInsertDef(InsertStatement statement) {
        return new TdChainInsertDef(statement, this, flexMapper);
    }

    @Override
    public TdChainInsertIntoTableDef newInsertIntoTableDef() {
        return new TdChainInsertIntoTableDef(this, flexMapper);
    }

    @Override
    public TdChainInsertIntoColumnsDef newInsertIntoColumnsDef(InsertStatement statement) {
        return new TdChainInsertIntoColumnsDef(statement, this, flexMapper);
    }

    @Override
    public TdChainInsertIntoValuesDef newInsertIntoValuesDef(InsertStatement statement) {
        return new TdChainInsertIntoValuesDef(statement, this, flexMapper);
    }
}
