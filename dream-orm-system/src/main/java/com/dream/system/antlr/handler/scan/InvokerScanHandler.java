package com.dream.system.antlr.handler.scan;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.smt.InvokerStatement;
import com.dream.antlr.smt.Statement;
import com.dream.system.antlr.invoker.ScanInvoker;

/**
 * 未展开 Invoker 扫描处理器。
 * 收集渲染后仍没有实际 AST 替换节点的 InvokerStatement，用于区分动态参数 SQL 并保留其参数绑定信息。
 */
public class InvokerScanHandler extends AbstractHandler {
    private final ScanInvoker.ScanInfo scanInfo;

    public InvokerScanHandler(ScanInvoker.ScanInfo scanInfo) {
        this.scanInfo = scanInfo;
    }

    @Override
    protected String handlerAfter(Statement statement, Assist assist, String sql, int life) throws AntlrException {
        if (statement.getActualStatement() == null) {
            scanInfo.add((InvokerStatement) statement);
        }
        return super.handlerAfter(statement, assist, sql, life);
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof InvokerStatement;
    }
}
