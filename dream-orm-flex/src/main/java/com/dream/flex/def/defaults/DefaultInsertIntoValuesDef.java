package com.dream.flex.def.defaults;

import com.dream.antlr.smt.InsertStatement;
import com.dream.flex.def.AbstractInsertDef;
import com.dream.flex.def.InsertIntoValuesDef;
import com.dream.flex.factory.FlexInsertFactory;

/**
 * 默认 INSERT VALUES 值阶段。
 */
public class DefaultInsertIntoValuesDef extends AbstractInsertDef implements InsertIntoValuesDef {
    public DefaultInsertIntoValuesDef(InsertStatement statement, FlexInsertFactory creatorFactory) {
        super(statement, creatorFactory);
    }
}
