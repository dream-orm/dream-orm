package com.dream.flex.def;

import com.dream.antlr.smt.DeleteStatement;
import com.dream.flex.factory.FlexDeleteFactory;

/**
 * Flex 删除链公共基类。
 * 保存正在逐步构建的删除 AST 与阶段工厂，使 {@code delete/where} 等默认接口方法可以延续同一条语句链。
 */
public abstract class AbstractDeleteDef implements DeleteDef {
    private DeleteStatement statement;
    private FlexDeleteFactory creatorFactory;

    public AbstractDeleteDef(DeleteStatement statement, FlexDeleteFactory creatorFactory) {
        this.statement = statement;
        this.creatorFactory = creatorFactory;
    }

    @Override
    public DeleteStatement statement() {
        return statement;
    }

    @Override
    public FlexDeleteFactory creatorFactory() {
        return creatorFactory;
    }
}
