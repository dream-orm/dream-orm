package com.dream.antlr.smt;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.sql.ToSQL;

import java.util.List;

/**
 * 可翻译 SQL AST 节点的最小接口。
 * 节点接收方言、翻译上下文和 Invoker 链后输出对应 SQL 片段。
 */
public interface IStatement {
    String toString(ToSQL toSQL, Assist assist, List<Invoker> invokerList) throws AntlrException;
}
