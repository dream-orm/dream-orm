package com.dream.system.config;

import com.dream.system.typehandler.handler.TypeHandler;

import java.sql.PreparedStatement;
import java.sql.SQLException;

/**
 * SQL 绑定参数描述。
 * 保存参数路径、JDBC 类型、值以及对应 TypeHandler；实际占位符位置在 PreparedStatement 绑定时传入。
 */
public class MappedParam {
    private int jdbcType;
    private String paramName;
    private Object paramValue;
    private TypeHandler typeHandler;

    public int getJdbcType() {
        return jdbcType;
    }

    public MappedParam setJdbcType(int jdbcType) {
        this.jdbcType = jdbcType;
        return this;
    }

    public String getParamName() {
        return paramName;
    }

    public MappedParam setParamName(String paramName) {
        this.paramName = paramName;
        return this;
    }

    public Object getParamValue() {
        return paramValue;
    }

    public MappedParam setParamValue(Object paramValue) {
        this.paramValue = paramValue;
        return this;
    }

    public TypeHandler getTypeHandler() {
        return typeHandler;
    }

    public MappedParam setTypeHandler(TypeHandler typeHandler) {
        this.typeHandler = typeHandler;
        return this;
    }

    public void setParam(PreparedStatement statement, int index) throws SQLException {
        typeHandler.setParam(statement, index, paramValue, jdbcType);
    }
}
