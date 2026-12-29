package com.dream.tdengine.statement;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.MyFunctionStatement;
import com.dream.antlr.sql.ToSQL;

import java.util.List;

/**
 * TDengine 时序窗口的 FILL 子句 AST。
 * 把填充策略及可选填充值渲染为 {@code FILL(...)}。
 */
public class TdFillStatement extends MyFunctionStatement {
    @Override
    public String toString(ToSQL toSQL, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " FILL(" + toSQL.toStr(paramsStatement, assist, invokerList) + ")";
    }
}
