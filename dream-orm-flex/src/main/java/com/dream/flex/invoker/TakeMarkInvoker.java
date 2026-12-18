package com.dream.flex.invoker;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.AbstractInvoker;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.InvokerStatement;
import com.dream.antlr.sql.ToSQL;
import com.dream.flex.statement.TakeMarkInvokerStatement;
import com.dream.system.antlr.invoker.MarkInvoker;

import java.util.List;

/**
 * Flex 字面量参数登记 Invoker。
 * 将链式 API 中传入的常量登记到 {@link MarkInvoker} 的参数列表，并在 SQL 中输出占位符 {@code ?}，
 * 使 Flex 条件值与原生 PreparedStatement 参数绑定保持一致。
 */
public class TakeMarkInvoker extends AbstractInvoker {
    public static final String FUNCTION = "dream_flex_take_mark";

    @Override
    public String function() {
        return FUNCTION;
    }

    @Override
    public String invoker(InvokerStatement invokerStatement, Assist assist, ToSQL toSQL, List<Invoker> invokerList) throws AntlrException {
        TakeMarkInvokerStatement takeMarkInvokerStatement = (TakeMarkInvokerStatement) invokerStatement;
        MarkInvoker markInvoker = (MarkInvoker) assist.getInvoker(MarkInvoker.FUNCTION);
        markInvoker.getParamInfoList().add(new MarkInvoker.ParamInfo(takeMarkInvokerStatement.getColumn(), takeMarkInvokerStatement.getValue()));
        return "?";
    }

}
