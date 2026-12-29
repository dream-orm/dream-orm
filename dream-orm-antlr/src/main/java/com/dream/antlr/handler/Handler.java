package com.dream.antlr.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.sql.ToSQL;

import java.util.List;
import java.util.Queue;

/**
 * SQL AST 翻译前、后两阶段处理器。
 * 处理器可替换当前 AST 节点或改写其渲染结果，并可声明绑定处理器以完成父子节点协作。
 */
public interface Handler {

    /**
     * 翻译抽象树前的操作，列如修改抽象树
     *
     * @param statement    字符串SQL对应的抽象树
     * @param assist       翻译辅助工具
     * @param toSQL        翻译目标SQL的方言
     * @param handlerQueue 当前抽象树应用的所有@函数处理器
     * @param invokerList  正在执行当前抽象树的所有@函数
     * @return 最终需要翻译的抽象树
     * @throws AntlrException
     */
    Statement handlerBefore(Statement statement, Assist assist, ToSQL toSQL, Queue<Handler> handlerQueue, List<Invoker> invokerList) throws AntlrException;

    /**
     * 翻译抽象树后的操作
     *
     * @param statement 字符串SQL对应的抽象树
     * @param assist    翻译辅助工具
     * @param sql       翻译后的目标SQL
     * @return 最终执行的SQL
     * @throws AntlrException
     */
    String handlerAfter(Statement statement, Assist assist, String sql) throws AntlrException;

}
