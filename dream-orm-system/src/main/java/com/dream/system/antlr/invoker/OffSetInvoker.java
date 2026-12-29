package com.dream.system.antlr.invoker;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.Handler;
import com.dream.antlr.invoker.AbstractInvoker;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.InvokerStatement;
import com.dream.antlr.smt.ListColumnStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.sql.ToSQL;
import com.dream.system.antlr.handler.page.PageHandler;
import com.dream.system.config.MethodInfo;

import java.util.List;

/**
 * {@code @offset} 内联分页 Invoker。
 * 参数顺序为 {@code (sql, pageSize, startRow)}，通过 PageHandler 按 OFFSET 形式改写查询并统计总数。
 */
public class OffSetInvoker extends AbstractInvoker {
    public static final String FUNCTION = "offset";
    PageHandler pageHandler;

    @Override
    public String invoker(InvokerStatement invokerStatement, Assist assist, ToSQL toSQL, List<Invoker> invokerList) throws AntlrException {
        MethodInfo methodInfo = assist.getCustom(MethodInfo.class);
        pageHandler = new PageHandler(this, methodInfo);
        Statement[] columnList = ((ListColumnStatement) invokerStatement.getParamStatement()).getColumnList();
        pageHandler.setParamList(columnList[1], columnList[2], true);
        String sql = toSQL.toStr(columnList[0], assist, invokerList);
        invokerStatement.setActualStatement(columnList[0]);
        return sql;
    }

    @Override
    public Handler[] handler() {
        return new Handler[]{pageHandler};
    }

    @Override
    public String function() {
        return FUNCTION;
    }
}
