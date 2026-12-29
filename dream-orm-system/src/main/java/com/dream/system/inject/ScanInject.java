package com.dream.system.inject;


import com.dream.antlr.factory.InvokerFactory;
import com.dream.antlr.smt.InvokerStatement;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.util.AntlrUtil;
import com.dream.system.antlr.invoker.ScanInvoker;
import com.dream.system.config.MethodInfo;

/**
 * 表扫描注入器。
 * 在每个 SQL 外层注册 ScanInvoker，用于提取命令类型、表访问集合、参数和最终 SQL。
 */
public class ScanInject implements Inject {

    @Override
    public int order() {
        return 1100;
    }

    @Override
    public void inject(MethodInfo methodInfo) {
        InvokerFactory invokerFactory = methodInfo.getConfiguration().getInvokerFactory();
        if (invokerFactory.getInvoker(ScanInvoker.FUNCTION) == null) {
            invokerFactory.addInvoker(ScanInvoker.FUNCTION, ScanInvoker::new);
        }
        PackageStatement statement = methodInfo.getStatement();
        InvokerStatement scanStatement = AntlrUtil.invokerStatement(ScanInvoker.FUNCTION, statement.getStatement());
        statement.setStatement(scanStatement);
    }
}
