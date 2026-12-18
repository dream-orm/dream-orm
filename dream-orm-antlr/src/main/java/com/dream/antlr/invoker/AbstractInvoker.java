package com.dream.antlr.invoker;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.Handler;
import com.dream.antlr.smt.InvokerStatement;
import com.dream.antlr.sql.ToSQL;

import java.util.List;

/**
 * Invoker 的通用生命周期基类。
 * 执行期间把当前实例压入调用链，以便子节点判断上下文；结束时移出链并恢复可访问状态，同时懒初始化其 AST 处理器。
 */
public abstract class AbstractInvoker implements Invoker {
    private boolean accessible = true;
    private Handler[] handlers = null;

    @Override
    public Handler[] handlers() {
        if (handlers == null) {
            handlers = handler();
        }
        return handlers;
    }

    @Override
    public String invoke(InvokerStatement invokerStatement, Assist assist, ToSQL toSQL, List<Invoker> invokerList) throws AntlrException {
        before(invokerList);
        String sql = invoker(invokerStatement, assist, toSQL, invokerList);
        after(invokerList);
        return sql;
    }

    protected void before(List<Invoker> invokerList) {
        invokerList.add(this);
    }

    protected abstract String invoker(InvokerStatement invokerStatement, Assist assist, ToSQL toSQL, List<Invoker> invokerList) throws AntlrException;

    protected void after(List<Invoker> invokerList) {
        invokerList.remove(this);
        if (!this.isAccessible()) {
            this.setAccessible(true);
        }
    }

    protected Handler[] handler() {
        return new Handler[0];
    }

    @Override
    public boolean isAccessible() {
        return accessible;
    }

    @Override
    public void setAccessible(boolean accessible) {
        this.accessible = accessible;
    }
}
