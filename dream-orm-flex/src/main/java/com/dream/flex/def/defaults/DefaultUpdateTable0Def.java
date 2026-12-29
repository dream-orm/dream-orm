package com.dream.flex.def.defaults;

import com.dream.antlr.smt.UpdateStatement;
import com.dream.flex.def.AbstractUpdateDef;
import com.dream.flex.def.UpdateTableDef;
import com.dream.flex.factory.FlexUpdateFactory;

/**
 * 默认 UPDATE 目标表阶段，从空更新 AST 开始构建语句。
 */
public class DefaultUpdateTable0Def extends AbstractUpdateDef implements UpdateTableDef {
    public DefaultUpdateTable0Def(FlexUpdateFactory creatorFactory) {
        super(new UpdateStatement(), creatorFactory);
    }
}
