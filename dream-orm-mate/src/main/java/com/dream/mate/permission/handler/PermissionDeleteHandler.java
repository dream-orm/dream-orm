package com.dream.mate.permission.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.DeleteStatement;
import com.dream.antlr.smt.FromStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.permission.invoker.PermissionInjectInvoker;

import java.util.List;

/**
 * 数据权限 DELETE 处理器。
 * 为主表和直接 JOIN 注入权限条件，显式 JOIN 写入 ON，其余写入 WHERE。
 */
public class PermissionDeleteHandler extends AbstractHandler {
    private final PermissionInjectInvoker permissionInjectInvoker;

    public PermissionDeleteHandler(
            PermissionInjectInvoker permissionInjectInvoker
    ) {
        this.permissionInjectInvoker = permissionInjectInvoker;
    }

    @Override
    protected Statement handlerBefore(
            Statement statement,
            Assist assist,
            ToSQL toSQL,
            List<Invoker> invokerList,
            int life
    ) throws AntlrException {
        DeleteStatement deleteStatement = (DeleteStatement) statement;
        Statement joinList = null;
        if (deleteStatement.getTableReferences()
                instanceof FromStatement) {
            joinList = ((FromStatement)
                    deleteStatement.getTableReferences()).getJoinList();
        }
        PermissionConditionUtil.inject(
                assist,
                permissionInjectInvoker,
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
