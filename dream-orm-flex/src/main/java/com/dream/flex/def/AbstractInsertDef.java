package com.dream.flex.def;

import com.dream.antlr.smt.InsertStatement;
import com.dream.flex.factory.FlexInsertFactory;

/**
 * Flex 插入链公共基类。
 * 保存目标表、列和值阶段共享的插入 AST 以及用于创建后续节点的工厂。
 */
public abstract class AbstractInsertDef implements InsertDef {
    private InsertStatement statement;
    private FlexInsertFactory creatorFactory;

    public AbstractInsertDef(InsertStatement statement, FlexInsertFactory creatorFactory) {
        this.statement = statement;
        this.creatorFactory = creatorFactory;
    }

    @Override
    public InsertStatement statement() {
        return statement;
    }

    @Override
    public FlexInsertFactory creatorFactory() {
        return creatorFactory;
    }
}
