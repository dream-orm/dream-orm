package com.dream.system.antlr.handler.non;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.smt.InvokerStatement;
import com.dream.antlr.smt.Statement;
import com.dream.system.antlr.invoker.ArgInvoker;
import com.dream.system.antlr.invoker.RemoveNullInvoker;

import java.util.List;

/**
 * 动态参数标记后置处理器。
 * 当 ArgInvoker 绑定的参数值按 RemoveNullInvoker 规则视为空时，移除对应绑定参数，并删除 SQL 中的占位符。
 */
public class ArgHandler extends AbstractHandler {
    private RemoveNullInvoker removeNullInvoker;

    public ArgHandler(RemoveNullInvoker removeNullInvoker) {
        this.removeNullInvoker = removeNullInvoker;
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof InvokerStatement && ArgInvoker.FUNCTION.equals(((InvokerStatement) statement).getFunction());
    }

    @Override
    public String handlerAfter(Statement statement, Assist assist, String sql, int life) throws AntlrException {
        ArgInvoker sqlInvoker = (ArgInvoker) assist.getInvoker(ArgInvoker.FUNCTION);
        List<ArgInvoker.ParamInfo> paramInfoList = sqlInvoker.getParamInfoList();
        if (paramInfoList != null) {
            int size = paramInfoList.size();
            Object value = paramInfoList.get(size - 1).getParamValue();
            if (removeNullInvoker.isEmpty(value)) {
                paramInfoList.remove(size - 1);
                return "";
            }
        }
        return sql;
    }
}
