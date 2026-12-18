package com.dream.flex.statement;

import com.dream.antlr.smt.InvokerStatement;
import com.dream.flex.invoker.TakeMarkInvoker;

/**
 * 链式 SQL 字面量参数 AST 节点。
 * 保存用于诊断的列名和待绑定值，并通过 {@link TakeMarkInvoker} 延迟转换为 SQL 参数标记。
 */
public class TakeMarkInvokerStatement extends InvokerStatement {
    private String column;
    private Object value;

    public TakeMarkInvokerStatement(String column, Object value) {
        this.column = column;
        this.value = value;
    }

    public int getNameId() {
        return InvokerStatement.class.getSimpleName().hashCode();
    }

    public String getColumn() {
        return column;
    }

    public Object getValue() {
        return value;
    }

    @Override
    public String getFunction() {
        return TakeMarkInvoker.FUNCTION;
    }
}
