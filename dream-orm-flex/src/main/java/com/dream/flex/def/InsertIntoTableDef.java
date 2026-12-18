package com.dream.flex.def;


/**
 * Flex INSERT INTO 表阶段，确定目标表后继续声明列清单或写入值。
 */
public interface InsertIntoTableDef<T extends InsertIntoColumnsDef> extends InsertDef {
    default T insertInto(TableDef tableDef) {
        statement().setTable(tableDef.getStatement().getColumn());
        return (T) creatorFactory().newInsertIntoColumnsDef(statement());
    }
}
