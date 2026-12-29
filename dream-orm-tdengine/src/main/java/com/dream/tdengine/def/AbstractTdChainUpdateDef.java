package com.dream.tdengine.def;

import com.dream.antlr.smt.UpdateStatement;
import com.dream.flex.def.AbstractUpdateDef;
import com.dream.flex.def.UpdateDef;
import com.dream.flex.factory.FlexUpdateFactory;
import com.dream.flex.mapper.FlexMapper;

/**
 * TDengine 链式更新定义的公共基类。
 * 复用 Flex 更新 AST，并负责通过 {@link FlexMapper} 执行最终 UPDATE 语句。
 */
public abstract class AbstractTdChainUpdateDef extends AbstractUpdateDef implements UpdateDef, TdChainUpdate {
    private FlexMapper flexMapper;

    public AbstractTdChainUpdateDef(UpdateStatement statement, FlexUpdateFactory creatorFactory, FlexMapper flexMapper) {
        super(statement, creatorFactory);
        this.flexMapper = flexMapper;
    }

    @Override
    public int execute() {
        return flexMapper.execute(this);
    }
}
