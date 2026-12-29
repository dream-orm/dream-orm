package com.dream.antlr.exception;

/**
 * ANTLR 解析和方言配置阶段的非受检异常。
 * 用于函数未注册、重复注册等调用方无法在渲染流程中恢复的错误。
 */
public class AntlrRunTimeException extends RuntimeException {
    public AntlrRunTimeException(String message) {
        super(message);
    }

    public AntlrRunTimeException(String message, Exception e) {
        super(message, e);
    }
}
