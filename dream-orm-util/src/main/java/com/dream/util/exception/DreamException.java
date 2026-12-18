package com.dream.util.exception;

import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.Set;

/**
 * Dream ORM 受检异常基类。
 * 除异常构造外，还提供异常根因提取与上下文拼装能力，避免 SQL 编译、反射和驱动层重复处理异常链。
 */
public class DreamException extends Exception {
    public DreamException(String msg) {
        super(msg);
    }

    public DreamException(String msg, Throwable e) {
        super(msg, e);
    }

    /**
     * 提取异常链最底层的根因描述，包含根因类型，避免只拿到 "null" 或表层包装信息。
     * 对成环的异常链做检测，防止死循环。
     */
    public static String causeMessage(Throwable e) {
        if (e == null) {
            return "";
        }
        Throwable root = e;
        Set<Throwable> visited = Collections.newSetFromMap(new IdentityHashMap<Throwable, Boolean>());
        visited.add(root);
        while (root.getCause() != null && !visited.contains(root.getCause())) {
            root = root.getCause();
            visited.add(root);
        }
        String message = root.getMessage();
        // 多行的详细报错（如带 SQL 定位信息）用简类名，避免冗长包名干扰阅读
        boolean detailed = message != null && message.indexOf('\n') >= 0;
        String name = detailed ? root.getClass().getSimpleName() : root.getClass().getName();
        return message == null || message.isEmpty() ? name : name + ": " + message;
    }

    /**
     * 组装 "上下文 + 根因类型 + 根因消息" 的详细错误描述。
     */
    public static String detail(String context, Throwable e) {
        String cause = causeMessage(e);
        if (context == null || context.isEmpty()) {
            return cause;
        }
        if (cause == null || cause.isEmpty()) {
            return context;
        }
        return context + "\n原因：" + cause;
    }

    /**
     * null 安全的类型名。异常消息拼接时对象本身可能就是报错的根源（为 null），
     * 直接调用 type.getName() 会再次抛出 NPE 并掩盖原始异常。
     */
    public static String className(Class<?> type) {
        return type == null ? "null" : type.getName();
    }
}
