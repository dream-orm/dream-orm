package com.dream.flex.def;

import com.dream.antlr.smt.QueryStatement;
import com.dream.flex.factory.FlexQueryFactory;

/**
 * Flex 查询语句公共接口。
 * 将链式构建的查询定义暴露为可编译的 Statement。
 */
public interface QueryDef {
    FlexQueryFactory creatorFactory();

    QueryStatement statement();
}
