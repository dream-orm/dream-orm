package com.dream.flex.config;

/**
 * Flex 表达式使用的 CAST/CONVERT 目标数据类型。
 * 枚举名会作为目标 SQL 类型名传给数据库函数。
 */
public enum DataType {
    CHAR,
    SIGNED,
    FLOAT,
    DECIMAL,
    TIME,
    DATE,
    DATETIME,

}
