package com.dream.flex.def;

import com.dream.antlr.smt.InsertStatement;
import com.dream.flex.factory.FlexInsertFactory;


/**
 * Flex 插入语句公共接口。
 * 将链式插入定义转换为 AST Statement。
 */
public interface InsertDef {
    FlexInsertFactory creatorFactory();

    InsertStatement statement();
}
