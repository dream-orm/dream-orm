package com.dream.system.config;

/**
 * Mapper 方法参数定义。
 * 保存反射得到的参数名和 Java 类型，供 Mapper 代理构造方法实参与模板参数映射。
 */
public class MethodParam {
    private String paramName;
    private Class<?> paramType;

    public MethodParam(String paramName, Class<?> paramType) {
        this.paramName = paramName;
        this.paramType = paramType;
    }

    public String getParamName() {
        return paramName;
    }

    public Class<?> getParamType() {
        return paramType;
    }
}
