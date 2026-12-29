package com.dream.mate.tenant.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.UpdateStatement;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.tenant.invoker.TenantInjectInvoker;

import java.util.List;

/**
 * 租户 UPDATE 处理器。
 * 为单表及多表 UPDATE 注入当前租户限制，并保持显式 JOIN 与逗号连接的过滤语义。
 */
public class TenantUpdateHandler extends AbstractHandler {
    private final TenantInjectInvoker tenantInjectInvoker;

    public TenantUpdateHandler(TenantInjectInvoker tenantInjectInvoker) {
        this.tenantInjectInvoker = tenantInjectInvoker;
    }

    @Override
    protected Statement handlerBefore(Statement statement, Assist assist, ToSQL toSQL, List<Invoker> invokerList, int life) throws AntlrException {
        UpdateStatement updateStatement = (UpdateStatement) statement;
        TenantConditionUtil.inject(
                assist,
                tenantInjectInvoker,
                updateStatement,
                updateStatement.getTable(),
                updateStatement.getJoinList()
        );
        return updateStatement;
    }

    @Override
    protected boolean interest(Statement statement, Assist sqlAssist) {
        return statement instanceof UpdateStatement;
    }
}
