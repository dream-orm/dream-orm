package com.dream.mate.permission.invoker;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.Handler;
import com.dream.antlr.invoker.AbstractInvoker;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.InvokerStatement;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.permission.handler.PermissionDeleteHandler;
import com.dream.mate.permission.handler.PermissionQueryHandler;
import com.dream.mate.permission.handler.PermissionUpdateHandler;
import com.dream.mate.permission.inject.PermissionHandler;
import com.dream.system.config.MethodInfo;

import java.util.List;

/**
 * 数据权限总控 Invoker。
 * 注册查询、更新和删除处理器，在对应语句的表访问点按策略追加权限条件。
 */
public class PermissionInjectInvoker extends AbstractInvoker {
    public static final String FUNCTION = "dream_mate_permission_inject";
    private PermissionHandler permissionHandler;

    public PermissionInjectInvoker(PermissionHandler permissionHandler) {
        this.permissionHandler = permissionHandler;
    }

    @Override
    public String function() {
        return FUNCTION;
    }

    @Override
    protected String invoker(InvokerStatement invokerStatement, Assist assist, ToSQL toSQL, List<Invoker> invokerList) throws AntlrException {
        String sql = toSQL.toStr(invokerStatement.getParamStatement(), assist, invokerList);
        invokerStatement.setActualStatement(invokerStatement.getParamStatement());
        return sql;
    }

    @Override
    protected Handler[] handler() {
        return new Handler[]{
                new PermissionQueryHandler(this),
                new PermissionUpdateHandler(this),
                new PermissionDeleteHandler(this)
        };
    }

    public boolean isPermissionInject(Assist assist, String table) {
        MethodInfo methodInfo = assist.getCustom(MethodInfo.class);
        return permissionHandler.isPermissionInject(methodInfo, table);
    }
}
