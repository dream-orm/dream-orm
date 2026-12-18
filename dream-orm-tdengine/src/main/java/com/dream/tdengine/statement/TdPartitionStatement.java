package com.dream.tdengine.statement;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.MyFunctionStatement;
import com.dream.antlr.sql.ToSQL;

import java.util.List;

/**
 * TDengine PARTITION BY 子句 AST。
 * 把分区列列表渲染为 {@code PARTITION BY(...)}，用于按标签或普通列划分时序计算范围。
 */
public class TdPartitionStatement extends MyFunctionStatement {
    @Override
    public String toString(ToSQL toSQL, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " PARTITION BY(" + toSQL.toStr(paramsStatement, assist, invokerList) + ")";
    }
}
