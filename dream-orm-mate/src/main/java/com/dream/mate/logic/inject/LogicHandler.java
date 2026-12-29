package com.dream.mate.logic.inject;

import com.dream.mate.logic.bean.LogicField;
import com.dream.system.config.MethodInfo;
import com.dream.system.table.TableInfo;

import java.util.List;

/**
 * 逻辑删除策略回调。
 * 定义逻辑列、正常值与删除值，并可按 Mapper 方法和表名决定是否启用逻辑删除及附带更新字段。
 */
public interface LogicHandler {

    /**
     * 判断是否应用逻辑删除
     *
     * @param methodInfo mapper方法详尽信息
     * @param table      主表
     * @return
     */
    default boolean isLogic(MethodInfo methodInfo, String table) {
        if (methodInfo != null) {
            TableInfo tableInfo = methodInfo.getConfiguration().getTableFactory().getTableInfo(table);
            return tableInfo != null && tableInfo.getColumnInfo(getLogicColumn(table)) != null;
        }
        return false;
    }

    /**
     * 未删除的标识
     *
     * @return
     */
    default String getNormalValue() {
        return "0";
    }

    /**
     * 删除后的标识
     *
     * @return
     */
    default String getDeletedValue() {
        return "1";
    }

    /**
     * 软删除，其他待更新字段值
     *
     * @param methodInfo mapper方法详尽信息
     * @param table      主表
     * @return 其他待更新字段值
     */
    default List<LogicField> logicFields(MethodInfo methodInfo, String table) {
        return null;
    }

    /**
     * 逻辑删除字段
     *
     * @param table 主表
     * @return
     */
    String getLogicColumn(String table);

}
