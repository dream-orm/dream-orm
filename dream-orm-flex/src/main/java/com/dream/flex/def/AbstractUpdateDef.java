package com.dream.flex.def;

import com.dream.antlr.smt.UpdateStatement;
import com.dream.flex.factory.FlexUpdateFactory;

/**
 * Flex 更新链公共基类。
 * 保存目标表、SET 字段和 WHERE 阶段共享的更新 AST 以及用于创建后续节点的工厂。
 */
public abstract class AbstractUpdateDef implements UpdateDef {
    private UpdateStatement statement;
    private FlexUpdateFactory creatorFactory;

    public AbstractUpdateDef(UpdateStatement statement, FlexUpdateFactory creatorFactory) {
        this.statement = statement;
        this.creatorFactory = creatorFactory;
    }

    @Override
    public UpdateStatement statement() {
        return statement;
    }

    @Override
    public FlexUpdateFactory creatorFactory() {
        return creatorFactory;
    }
}
