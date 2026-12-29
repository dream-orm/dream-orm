package com.dream.flex.factory;

import com.dream.antlr.smt.InsertStatement;
import com.dream.flex.def.InsertDef;
import com.dream.flex.def.InsertIntoColumnsDef;
import com.dream.flex.def.InsertIntoTableDef;
import com.dream.flex.def.InsertIntoValuesDef;

/**
 * Flex 插入链的阶段工厂。
 * 统一创建目标表、列、VALUES 和最终插入节点，使方言模块可以注入专用 AST 或执行能力。
 */
public interface FlexInsertFactory
        <InsertIntoTable extends InsertIntoTableDef<InsertIntoColumns>,
                InsertIntoColumns extends InsertIntoColumnsDef<InsertIntoValues, Insert>,
                InsertIntoValues extends InsertIntoValuesDef<Insert>,
                Insert extends InsertDef> {

    InsertIntoTable newInsertIntoTableDef();

    InsertIntoColumns newInsertIntoColumnsDef(InsertStatement statement);

    InsertIntoValues newInsertIntoValuesDef(InsertStatement statement);

    Insert newInsertDef(InsertStatement statement);
}
