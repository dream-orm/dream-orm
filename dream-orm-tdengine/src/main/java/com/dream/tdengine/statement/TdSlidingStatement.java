package com.dream.tdengine.statement;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.MyFunctionStatement;
import com.dream.antlr.sql.ToSQL;

import java.util.List;

/**
 * TDengine 时序窗口的 SLIDING 子句 AST。
 * 将滑动步长渲染为 {@code SLIDING(...)}。
 */
public class TdSlidingStatement extends MyFunctionStatement {
    @Override
    public String toString(ToSQL toSQL, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " SLIDING(" + toSQL.toStr(paramsStatement, assist, invokerList) + ")";
    }
}
