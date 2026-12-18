package com.dream.util.exception;

/**
 * Dream ORM 运行时异常。
 * 通常用于不可恢复的配置错误、反射失败和运行时状态错误，并复用受检异常的根因诊断格式。
 */
public class DreamRunTimeException extends RuntimeException {
    public DreamRunTimeException(String msg) {
        super(msg);
    }

    public DreamRunTimeException(Exception e) {
        super(e);
    }

    public DreamRunTimeException(String msg, Throwable e) {
        super(msg, e);
    }

    /**
     * 用上下文和根因构造异常，既保留完整 cause 链，又让报错信息包含根因类型与消息。
     */
    public static DreamRunTimeException of(String context, Throwable e) {
        return new DreamRunTimeException(DreamException.detail(context, e), e);
    }

    /**
     * 提取异常链最底层的根因描述。
     */
    public static String causeMessage(Throwable e) {
        return DreamException.causeMessage(e);
    }

    /**
     * 组装 "上下文 + 根因类型 + 根因消息" 的详细错误描述。
     */
    public static String detail(String context, Throwable e) {
        return DreamException.detail(context, e);
    }

    /**
     * null 安全的类型名，用于异常消息拼接。
     */
    public static String className(Class<?> type) {
        return DreamException.className(type);
    }
}
