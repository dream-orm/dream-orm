package com.dream.antlr.invoker;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.Handler;
import com.dream.antlr.smt.InvokerStatement;
import com.dream.antlr.sql.ToSQL;

import java.util.List;

/**
 * {@code @函数} 的求值与 AST 处理契约。
 * Invoker 负责把函数节点翻译为 SQL 或替换为实际 AST，并可向遍历链提供额外的结构改写处理器。
 */
public interface Invoker {
    /**
     * 翻译@函数抽象树
     *
     * @param invokerStatement @函数抽象树
     * @param assist           翻译辅助工具
     * @param toSQL            翻译目标SQL的方言
     * @param invokerList      正在执行当前抽象树的所有@函数
     * @return 对应的SQL
     * @throws AntlrException
     */
    String invoke(InvokerStatement invokerStatement, Assist assist, ToSQL toSQL, List<Invoker> invokerList) throws AntlrException;

    /**
     * 当前@函数关联的处理类
     *
     * @return
     */
    Handler[] handlers();

    /**
     * 决定@函数有效
     *
     * @return
     */
    boolean isAccessible();

    /**
     * 设置@函数是否有效
     *
     * @param accessible
     */
    void setAccessible(boolean accessible);

    /**
     * 当前@函数对应的方法名
     *
     * @return
     */
    String function();
}
