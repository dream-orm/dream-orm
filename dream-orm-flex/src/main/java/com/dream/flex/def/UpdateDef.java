package com.dream.flex.def;

import com.dream.antlr.smt.UpdateStatement;
import com.dream.flex.factory.FlexUpdateFactory;


/**
 * Flex 更新语句公共接口。
 * 封装链式 UPDATE 定义的 Statement 输出。
 */
public interface UpdateDef {
    FlexUpdateFactory creatorFactory();

    UpdateStatement statement();
}
