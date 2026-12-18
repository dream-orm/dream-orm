package com.dream.mate.version.inject;

import com.dream.antlr.factory.InvokerFactory;
import com.dream.antlr.smt.InvokerStatement;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.util.AntlrUtil;
import com.dream.mate.version.invoker.CurVersionGetInvoker;
import com.dream.mate.version.invoker.NextVersionGetInvoker;
import com.dream.mate.version.invoker.VersionInvoker;
import com.dream.system.config.MethodInfo;
import com.dream.system.inject.Inject;

/**
 * 乐观锁注入器。
 * 为 SQL AST 包裹版本 Invoker，并注册更新处理器及当前版本、下一版本占位值的读取器。
 */
public class VersionInject implements Inject {
    private VersionHandler versionHandler;

    public VersionInject(VersionHandler versionHandler) {
        this.versionHandler = versionHandler;
    }

    @Override
    public int order() {
        return 40;
    }

    @Override
    public void inject(MethodInfo methodInfo) {
        InvokerFactory invokerFactory = methodInfo.getConfiguration().getInvokerFactory();
        if (invokerFactory.getInvoker(VersionInvoker.FUNCTION) == null) {
            invokerFactory.addInvoker(VersionInvoker.FUNCTION, () -> new VersionInvoker(versionHandler));
        }
        if (invokerFactory.getInvoker(CurVersionGetInvoker.FUNCTION) == null) {
            invokerFactory.addInvoker(CurVersionGetInvoker.FUNCTION, () -> new CurVersionGetInvoker(versionHandler));
        }
        if (invokerFactory.getInvoker(NextVersionGetInvoker.FUNCTION) == null) {
            invokerFactory.addInvoker(NextVersionGetInvoker.FUNCTION, () -> new NextVersionGetInvoker(versionHandler));
        }
        PackageStatement statement = methodInfo.getStatement();
        InvokerStatement invokerStatement = AntlrUtil.invokerStatement(VersionInvoker.FUNCTION, statement.getStatement());
        statement.setStatement(invokerStatement);
    }

    public VersionHandler getVersionHandler() {
        return versionHandler;
    }

    /**
     * @deprecated 使用 {@link #getVersionHandler()}。
     */
    @Deprecated
    public VersionHandler getLogicHandler() {
        return getVersionHandler();
    }
}
