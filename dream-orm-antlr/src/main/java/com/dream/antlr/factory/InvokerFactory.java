package com.dream.antlr.factory;

import com.dream.antlr.invoker.Invoker;

import java.util.function.Supplier;

/**
 * SQL 函数 Invoker 注册表。
 * 通过函数名查找负责解析 {@code @name(...)} 的 Invoker，并允许上层注册业务或方言专用函数。
 */
public interface InvokerFactory {

    /**
     * 增加自定义@函数
     *
     * @param function @函数方法名
     * @param supplier 生成invoker
     */
    void addInvoker(String function, Supplier<Invoker> supplier);

    /**
     * 根据函数方法名获取对应的@函数
     *
     * @param function @函数方法名
     * @return
     */
    Invoker getInvoker(String function);
}
