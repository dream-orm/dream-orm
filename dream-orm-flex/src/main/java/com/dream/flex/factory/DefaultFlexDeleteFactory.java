package com.dream.flex.factory;

import com.dream.antlr.smt.DeleteStatement;
import com.dream.flex.def.DeleteDef;
import com.dream.flex.def.DeleteTableDef;
import com.dream.flex.def.DeleteWhereDef;
import com.dream.flex.def.defaults.DefaultDeleteDef;
import com.dream.flex.def.defaults.DefaultDeleteTableDef;
import com.dream.flex.def.defaults.DefaultDeleteWhereDef;

/**
 * 默认 Flex 删除工厂。
 * 为目标表、WHERE 和最终删除阶段创建标准链节点，不附加数据库专用语法。
 */
public class DefaultFlexDeleteFactory implements FlexDeleteFactory {
    @Override
    public DeleteTableDef newDeleteTableDef() {
        return new DefaultDeleteTableDef(this);
    }

    @Override
    public DeleteWhereDef newDeleteWhereDef(DeleteStatement statement) {
        return new DefaultDeleteWhereDef(statement, this);
    }

    @Override
    public DeleteDef newDeleteDef(DeleteStatement statement) {
        return new DefaultDeleteDef(statement, this);
    }
}
