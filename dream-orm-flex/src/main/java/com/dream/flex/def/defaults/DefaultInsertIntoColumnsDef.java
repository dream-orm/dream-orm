package com.dream.flex.def.defaults;

import com.dream.antlr.smt.InsertStatement;
import com.dream.flex.def.AbstractInsertDef;
import com.dream.flex.def.InsertIntoColumnsDef;
import com.dream.flex.factory.FlexInsertFactory;

/**
 * 默认 INSERT 列声明阶段。
 */
public class DefaultInsertIntoColumnsDef extends AbstractInsertDef implements InsertIntoColumnsDef {
    public DefaultInsertIntoColumnsDef(InsertStatement statement, FlexInsertFactory creatorFactory) {
        super(statement, creatorFactory);
    }
}
