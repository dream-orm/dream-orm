package com.dream.system.antlr.invoker;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.Handler;
import com.dream.antlr.invoker.AbstractInvoker;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.InvokerStatement;
import com.dream.antlr.sql.ToSQL;
import com.dream.antlr.util.ExprUtil;
import com.dream.system.antlr.handler.non.BraceHandler;
import com.dream.system.antlr.handler.non.ConditionHandler;
import com.dream.system.antlr.handler.non.FunctionHandler;
import com.dream.system.antlr.handler.non.ArgHandler;

import java.util.List;

/**
 * {@code @rm_null} 空值条件消除 Invoker。
 * 参数仅将 null 视为空：命中时移除占位参数和所在表达式；整个条件都被消去时输出 {@code 1=1} 保持语法有效。
 */
public class RemoveNullInvoker extends AbstractInvoker {

    public static final String FUNCTION = "rm_null";

    @Override
    public String invoker(InvokerStatement invokerStatement, Assist assist, ToSQL toSQL, List<Invoker> invokerList) throws AntlrException {
        String sql = toSQL.toStr(invokerStatement.getParamStatement(), assist, invokerList);
        if (ExprUtil.isEmpty(sql)) {
            sql = "1=1";
        }
        return sql;
    }

    @Override
    public Handler[] handler() {
        return new Handler[]{new ArgHandler(this), new ConditionHandler(), new BraceHandler(), new FunctionHandler()};
    }

    public boolean isEmpty(Object value) {
        return value == null;
    }

    @Override
    public String function() {
        return FUNCTION;
    }
}
