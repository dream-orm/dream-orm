package com.dream.flex.def;

import com.dream.antlr.smt.DeleteStatement;
import com.dream.flex.factory.FlexDeleteFactory;

/**
 * Flex 删除语句公共接口。
 * 将链式删除定义转换为可执行的 Statement。
 */
public interface DeleteDef {
    FlexDeleteFactory creatorFactory();

    DeleteStatement statement();
}
