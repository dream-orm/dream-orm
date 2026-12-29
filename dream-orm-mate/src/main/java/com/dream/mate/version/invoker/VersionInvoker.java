package com.dream.mate.version.invoker;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.Handler;
import com.dream.antlr.invoker.AbstractInvoker;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.InvokerStatement;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.version.handler.VersionUpdateHandler;
import com.dream.mate.version.inject.VersionHandler;
import com.dream.system.config.MethodInfo;

import java.util.List;

/**
 * 乐观锁总控 Invoker。
 * 注册版本更新处理器，在 UPDATE 编译时追加版本条件并写入下一版本值。
 */
public class VersionInvoker extends AbstractInvoker {
    public static final String FUNCTION = "dream_mate_version";
    private VersionHandler versionHandler;

    public VersionInvoker(VersionHandler versionHandler) {
        this.versionHandler = versionHandler;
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
        return new Handler[]{new VersionUpdateHandler(this)};
    }

    public boolean isVersion(Assist assist, String table) {
        MethodInfo methodInfo = assist.getCustom(MethodInfo.class);
        return versionHandler.isVersion(methodInfo, table);
    }


    public String getVersionColumn() {
        return versionHandler.getVersionColumn();
    }
}
