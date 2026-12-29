package com.dream.flex.factory;

import com.dream.antlr.smt.UpdateStatement;
import com.dream.flex.def.UpdateColumnDef;
import com.dream.flex.def.UpdateDef;
import com.dream.flex.def.UpdateTableDef;

/**
 * Flex 更新链的阶段工厂。
 * 统一创建目标表、SET 字段列和最终更新节点，支持数据库扩展模块返回专用链式实现。
 */
public interface FlexUpdateFactory
        <UpdateTable extends UpdateTableDef<UpdateColumn>,
                UpdateColumn extends UpdateColumnDef<UpdateColumn, Update>,
                Update extends UpdateDef> {
    UpdateTable newUpdateTableDef();

    UpdateColumn newUpdateColumnDef(UpdateStatement statement);

    Update newUpdateDef(UpdateStatement statement);
}
