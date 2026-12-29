package com.dream.mate.transform.inject;

import com.dream.antlr.invoker.Invoker;

import java.util.List;


/**
 * SQL 标识符拦截策略。
 * 判断解析得到的字段或表名是否需要按关键字规则处理，并可参考当前调用链上的 Invoker 上下文。
 */
public interface TransformHandler {

    /**
     * 关键字拦截
     *
     * @param column      字段名
     * @param invokerList 当前应用的@函数解析器
     * @return 是否是关键字
     */
    boolean intercept(String column, List<Invoker> invokerList);
}
