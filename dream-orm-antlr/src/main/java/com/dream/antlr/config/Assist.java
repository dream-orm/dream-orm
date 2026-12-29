package com.dream.antlr.config;

import com.dream.antlr.exception.AntlrRunTimeException;
import com.dream.antlr.factory.InvokerFactory;
import com.dream.antlr.invoker.Invoker;

import java.util.HashMap;
import java.util.Map;

/**
 * SQL 解析与翻译过程的上下文容器。
 * 在一次翻译中缓存按名称解析的 Invoker 实例，并按类型保存调用方扩展数据，
 * 使 Invoker、Handler 和方言都能访问当前 MappedStatement、参数包装器等共享状态。
 */
public class Assist {
    private Map<Class, Object> customObjMap;
    private Map<String, Invoker> invokerMap = new HashMap<>(16);
    private InvokerFactory invokerFactory;

    public Assist(InvokerFactory invokerFactory, Map<Class, Object> customObjMap) {
        this.invokerFactory = invokerFactory;
        this.customObjMap = customObjMap;
    }

    public Invoker getInvoker(String function) {
        Invoker invoker;
        invoker = invokerMap.get(function);
        if (invoker == null) {
            invoker = invokerFactory.getInvoker(function);
            if (invoker == null) {
                throw new AntlrRunTimeException("@" + function + "不存在");
            }
            invokerMap.put(function, invoker);
        }
        return invoker;
    }

    public <T> T getCustom(Class<T> type) {
        return customObjMap == null ? null : (T) customObjMap.get(type);
    }

    public <T> void setCustom(Class<T> type, T value) {
        if (customObjMap == null) {
            customObjMap = new HashMap<>(4);
        }
        customObjMap.put(type, value);
    }
}
