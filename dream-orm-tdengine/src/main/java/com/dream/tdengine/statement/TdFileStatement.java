package com.dream.tdengine.statement;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.MyFunctionStatement;
import com.dream.antlr.sql.ToSQL;

import java.util.List;

/**
 * TDengine INSERT 的 FILE 子句 AST。
 * 将文件路径参数渲染为 {@code FILE 'path'}，用于从文件批量导入数据。
 */
public class TdFileStatement extends MyFunctionStatement {
    @Override
    public String toString(ToSQL toSQL, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " FILE " + toSQL.toStr(paramsStatement, assist, invokerList);
    }
}
