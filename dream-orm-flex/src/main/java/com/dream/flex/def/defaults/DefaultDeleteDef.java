package com.dream.flex.def.defaults;

import com.dream.antlr.smt.DeleteStatement;
import com.dream.flex.def.AbstractDeleteDef;
import com.dream.flex.def.DeleteDef;
import com.dream.flex.factory.FlexDeleteFactory;

/**
 * 默认 DELETE 完成阶段，承载最终删除 AST。
 */
public class DefaultDeleteDef extends AbstractDeleteDef implements DeleteDef {
    public DefaultDeleteDef(DeleteStatement statement, FlexDeleteFactory creatorFactory) {
        super(statement, creatorFactory);
    }
}
