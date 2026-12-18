package com.dream.mate.tenant.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.DeleteStatement;
import com.dream.antlr.smt.FromStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.tenant.invoker.TenantInjectInvoker;

import java.util.List;

/**
 * 租户 DELETE 处理器。
 * 为单表及多表删除注入当前租户限制，并根据连接类型选择追加到 WHERE 或 JOIN ON。
 */
public class TenantDeleteHandler extends AbstractHandler {
    private final TenantInjectInvoker tenantInjectInvoker;

    public TenantDeleteHandler(TenantInjectInvoker tenantInjectInvoker) {
        this.tenantInjectInvoker = tenantInjectInvoker;
    }

    @Override
    protected Statement handlerBefore(Statement statement, Assist assist, ToSQL toSQL, List<Invoker> invokerList, int life) throws AntlrException {
        DeleteStatement deleteStatement = (DeleteStatement) statement;
        Statement joinList = null;
        if (deleteStatement.getTableReferences() instanceof FromStatement) {
            FromStatement references =
                    (FromStatement) deleteStatement.getTableReferences();
            joinList = references.getJoinList();
        }
        TenantConditionUtil.inject(
                assist,
                tenantInjectInvoker,
                deleteStatement,
                deleteStatement.getTable(),
                joinList
        );
        return deleteStatement;
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof DeleteStatement;
    }
}
