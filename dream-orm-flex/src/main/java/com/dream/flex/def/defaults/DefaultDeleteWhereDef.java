package com.dream.flex.def.defaults;

import com.dream.antlr.smt.DeleteStatement;
import com.dream.flex.def.AbstractDeleteDef;
import com.dream.flex.def.DeleteWhereDef;
import com.dream.flex.factory.FlexDeleteFactory;

/**
 * 默认 DELETE WHERE 条件阶段。
 */
public class DefaultDeleteWhereDef extends AbstractDeleteDef implements DeleteWhereDef {
    public DefaultDeleteWhereDef(DeleteStatement statement, FlexDeleteFactory creatorFactory) {
        super(statement, creatorFactory);
    }
}
