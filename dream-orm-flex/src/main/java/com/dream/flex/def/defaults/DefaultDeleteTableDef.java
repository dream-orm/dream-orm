package com.dream.flex.def.defaults;

import com.dream.antlr.smt.DeleteStatement;
import com.dream.flex.def.AbstractDeleteDef;
import com.dream.flex.def.DeleteTableDef;
import com.dream.flex.factory.FlexDeleteFactory;

/**
 * 默认 DELETE 目标表阶段，从空删除 AST 开始构建语句。
 */
public class DefaultDeleteTableDef extends AbstractDeleteDef implements DeleteTableDef {
    public DefaultDeleteTableDef(FlexDeleteFactory creatorFactory) {
        super(new DeleteStatement(), creatorFactory);
    }
}
