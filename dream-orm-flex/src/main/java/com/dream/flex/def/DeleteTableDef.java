package com.dream.flex.def;

/**
 * Flex DELETE FROM 表阶段，确定目标表后进入条件声明。
 */
public interface DeleteTableDef<T extends DeleteWhereDef> extends DeleteDef {

    default T delete(TableDef tableDef) {
        statement().setTable(tableDef.getStatement().getColumn());
        return (T) creatorFactory().newDeleteWhereDef(statement());
    }
}
