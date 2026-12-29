package com.dream.system.table;

import com.dream.system.annotation.Id;

import java.lang.reflect.Field;

/**
 * 数据库列元数据。
 * 保存所属表、数据库列名、Java 字段、属性名和 JDBC 类型，并依据字段上的 @Id 判断主键。
 */
public class ColumnInfo {
    private String table;
    private String column;
    private String name;
    private Field field;
    private int jdbcType;

    public ColumnInfo(String table, String column, Field field, int jdbcType) {
        this.table = table;
        this.column = column;
        this.field = field;
        this.jdbcType = jdbcType;
        this.name = field.getName();

    }

    public String getTable() {
        return table;
    }

    public String getColumn() {
        return column;
    }

    public int getJdbcType() {
        return jdbcType;
    }

    public String getName() {
        return name;
    }

    public Field getField() {
        return field;
    }

    public boolean isPrimary() {
        return field.getAnnotation(Id.class) != null;
    }
}
