package com.dream.mate.permission.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.FromStatement;
import com.dream.antlr.smt.QueryStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.permission.invoker.PermissionInjectInvoker;

import java.util.List;

/**
 * 数据权限 SELECT 处理器。
 * 在查询根节点统一注入主表和直接 JOIN 的权限条件，嵌套查询独立处理。
 */
public class PermissionQueryHandler extends AbstractHandler {
    private final PermissionInjectInvoker permissionInjectInvoker;

    public PermissionQueryHandler(PermissionInjectInvoker permissionInjectInvoker) {
        this.permissionInjectInvoker = permissionInjectInvoker;
    }

    @Override
    protected Statement handlerBefore(Statement statement, Assist assist, ToSQL toSQL, List<Invoker> invokerList, int life) throws AntlrException {
        QueryStatement queryStatement = (QueryStatement) statement;
        FromStatement fromStatement = queryStatement.getFromStatement();
        if (fromStatement != null) {
            PermissionConditionUtil.inject(
                    assist,
                    permissionInjectInvoker,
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
