package com.dream.mate.logic.bean;

/**
 * 逻辑删除时附带更新的字段描述。
 * 保存字段名与待写入 SQL 的值，用于在标记删除的同时维护删除时间、操作人等辅助列。
 */
public class LogicField {

    /**
     * 数据库字段名
     */
    private final String column;

    /**
     * 字段值，column=value带入SQL
     */
    private final String value;

    public LogicField(String column, String value) {
        this.column = column;
        this.value = value;
    }

    public String getColumn() {
        return column;
    }

    public String getValue() {
        return value;
    }
}
