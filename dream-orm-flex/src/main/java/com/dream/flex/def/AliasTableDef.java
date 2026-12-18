package com.dream.flex.def;

import com.dream.antlr.smt.AliasStatement;

/**
 * Flex 带别名表引用，在 SQL 渲染时为原表附加目标别名。
 */
public class AliasTableDef extends TableDef {
    protected AliasTableDef(AliasStatement statement) {
        super(statement);
    }

    @Override
    public TableDef as(String alias) {
        return super.as(alias);
    }
}
