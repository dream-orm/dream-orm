package com.dream.flex.factory;

import com.dream.antlr.smt.DeleteStatement;
import com.dream.flex.def.DeleteDef;
import com.dream.flex.def.DeleteTableDef;
import com.dream.flex.def.DeleteWhereDef;

/**
 * Flex 删除链的阶段工厂。
 * 通过泛型返回类型允许数据库扩展模块替换各阶段节点，同时保持通用链式 API 不变。
 */
public interface FlexDeleteFactory
        <DeleteTable extends DeleteTableDef<DeleteWhere>,
                DeleteWhere extends DeleteWhereDef,
                Delete extends DeleteDef> {

    DeleteTable newDeleteTableDef();

    DeleteWhere newDeleteWhereDef(DeleteStatement statement);

    Delete newDeleteDef(DeleteStatement statement);
}
