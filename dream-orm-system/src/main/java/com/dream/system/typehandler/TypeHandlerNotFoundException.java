package com.dream.system.typehandler;

import com.dream.util.exception.DreamException;

/**
 * TypeHandler 查找失败异常。
 * 当 Java 类型与 JDBC 类型组合没有注册对应转换器时抛出，用于明确暴露映射配置缺失。
 */
public class TypeHandlerNotFoundException extends DreamException {
    public TypeHandlerNotFoundException(String msg) {
        super(msg);
    }

    public TypeHandlerNotFoundException(String msg, Exception e) {
        super(msg, e);
    }
}
