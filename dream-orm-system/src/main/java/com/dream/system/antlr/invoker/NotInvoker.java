package com.dream.system.antlr.invoker;


/**
 * {@code @not} 空值条件消除 Invoker。
 * 在 {@link NonInvoker} 只过滤 null 的基础上，同时把空字符串视为空值。
 */
public class NotInvoker extends NonInvoker {
    public static final String FUNCTION = "not";

    @Override
    public boolean isEmpty(Object value) {
        return super.isEmpty(value) || "".equals(value.toString());
    }

    @Override
    public String function() {
        return FUNCTION;
    }
}
