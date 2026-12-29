package com.dream.mate.permission.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.UpdateStatement;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.permission.invoker.PermissionInjectInvoker;

import java.util.List;

/**
 * 数据权限 UPDATE 处理器。
 * 为主表和直接 JOIN 注入权限条件，并正确处理显式 JOIN 与逗号连接。
 */
public class PermissionUpdateHandler extends AbstractHandler {
    private final PermissionInjectInvoker permissionInjectInvoker;

    public PermissionUpdateHandler(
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
        UpdateStatement updateStatement = (UpdateStatement) statement;
        PermissionConditionUtil.inject(
                assist,
                permissionInjectInvoker,
                updateStatement,
                updateStatement.getTable(),
                updateStatement.getJoinList()
        );
        return updateStatement;
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof UpdateStatement;
    }
}
