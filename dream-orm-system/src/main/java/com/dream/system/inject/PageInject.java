package com.dream.system.inject;

import com.dream.antlr.factory.InvokerFactory;
import com.dream.antlr.smt.InvokerStatement;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.smt.SymbolStatement;
import com.dream.antlr.util.AntlrUtil;
import com.dream.system.antlr.invoker.LimitInvoker;
import com.dream.system.antlr.invoker.MarkInvoker;
import com.dream.system.antlr.invoker.OffSetInvoker;
import com.dream.system.config.MethodInfo;
import com.dream.util.common.ObjectUtil;

/**
 * 分页语句注入器。
 * 根据 MethodInfo 的分页配置包裹 LIMIT/OFFSET Invoker，使分页参数在运行时按目标方言计算。
 */
public class PageInject implements Inject {

    private final boolean offset;

    public PageInject(boolean offset) {
        this.offset = offset;
    }

    @Override
    public int order() {
        return 1000;
    }

    @Override
    public void inject(MethodInfo methodInfo) {
        String page = methodInfo.getPage();
        if (page != null) {
            InvokerFactory invokerFactory = methodInfo.getConfiguration().getInvokerFactory();
            PackageStatement statement = methodInfo.getStatement();
            String prefix = ObjectUtil.isNull(page) ? "" : (page + ".");
            String startRow = prefix + "startRow";
            String pageSize = prefix + "pageSize";
            InvokerStatement pageStatement;
            if (offset) {
                if (invokerFactory.getInvoker(OffSetInvoker.FUNCTION) == null) {
                    invokerFactory.addInvoker(OffSetInvoker.FUNCTION, OffSetInvoker::new);
                }
                pageStatement = AntlrUtil.invokerStatement(
                        OffSetInvoker.FUNCTION,
                        statement.getStatement(),
                        AntlrUtil.invokerStatement(MarkInvoker.FUNCTION, new SymbolStatement.LetterStatement(pageSize)),
                        AntlrUtil.invokerStatement(MarkInvoker.FUNCTION, new SymbolStatement.LetterStatement(startRow)));
            } else {
                if (invokerFactory.getInvoker(LimitInvoker.FUNCTION) == null) {
                    invokerFactory.addInvoker(LimitInvoker.FUNCTION, LimitInvoker::new);
                }
                pageStatement = AntlrUtil.invokerStatement(
                        LimitInvoker.FUNCTION,
                        statement.getStatement(),
                        AntlrUtil.invokerStatement(MarkInvoker.FUNCTION, new SymbolStatement.LetterStatement(startRow)),
                        AntlrUtil.invokerStatement(MarkInvoker.FUNCTION, new SymbolStatement.LetterStatement(pageSize)));
            }
            statement.setStatement(pageStatement);
        }
    }

    public boolean isOffset() {
        return offset;
    }
}
