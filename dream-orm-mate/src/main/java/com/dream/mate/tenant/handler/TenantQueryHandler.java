package com.dream.mate.tenant.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.FromStatement;
import com.dream.antlr.smt.QueryStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.tenant.invoker.TenantInjectInvoker;

import java.util.List;

/**
 * 租户 SELECT 处理器。
 * 在查询根节点统一注入主表与直接 JOIN 的租户过滤条件，嵌套查询由各自的 QueryStatement 独立处理。
 */
public class TenantQueryHandler extends AbstractHandler {
    private final TenantInjectInvoker tenantInjectInvoker;

    public TenantQueryHandler(TenantInjectInvoker tenantInjectInvoker) {
        this.tenantInjectInvoker = tenantInjectInvoker;
    }

    @Override
    protected Statement handlerBefore(Statement statement, Assist assist, ToSQL toSQL, List<Invoker> invokerList, int life) throws AntlrException {
        QueryStatement queryStatement = (QueryStatement) statement;
        FromStatement fromStatement = queryStatement.getFromStatement();
        if (fromStatement != null) {
            TenantConditionUtil.inject(
                    assist,
                    tenantInjectInvoker,
                    queryStatement,
                    fromStatement.getMainTable(),
                    fromStatement.getJoinList()
            );
        }
        return statement;
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof QueryStatement;
    }
}
