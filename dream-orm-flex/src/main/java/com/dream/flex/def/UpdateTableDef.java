package com.dream.flex.def;


/**
 * Flex UPDATE 表阶段，确定待更新表后继续声明 SET 字段。
 */
public interface UpdateTableDef<T extends UpdateColumnDef> extends UpdateDef {

    default T update(TableDef tableDef) {
        statement().setTable(tableDef.getStatement().getColumn());
        return (T) creatorFactory().newUpdateColumnDef(statement());
    }
}
