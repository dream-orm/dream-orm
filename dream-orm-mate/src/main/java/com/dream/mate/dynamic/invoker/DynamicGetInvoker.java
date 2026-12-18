package com.dream.mate.dynamic.invoker;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.AbstractInvoker;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.InvokerStatement;
import com.dream.antlr.smt.ListColumnStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.SymbolStatement;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.dynamic.inject.DynamicHandler;

import java.util.List;

/**
 * 动态表名取值 Invoker。
 * 将处理器根据逻辑表名计算出的实际表名直接内联到当前 SQL AST 中。
 */
public class DynamicGetInvoker extends AbstractInvoker {
    public static final String FUNCTION = "dream_mate_dynamic_get";
    private DynamicHandler dynamicHandler;

    public DynamicGetInvoker(DynamicHandler dynamicHandler) {
        this.dynamicHandler = dynamicHandler;
    }

    @Override
    protected String invoker(InvokerStatement invokerStatement, Assist assist, ToSQL toSQL, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) invokerStatement.getParamStatement()).getColumnList();
        String table = ((SymbolStatement) columnList[0]).getValue();
        return dynamicHandler.process(table);
    }

    @Override
    public String function() {
        return FUNCTION;
    }
}
