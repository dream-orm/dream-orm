package com.dream.mate.logic.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.FromStatement;
import com.dream.antlr.smt.QueryStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.logic.invoker.LogicInvoker;

import java.util.List;

/**
 * 逻辑删除查询处理器。
 * 在查询根节点统一过滤主表和直接 JOIN 的已删除数据，嵌套查询独立处理。
 */
public class LogicQueryHandler extends AbstractHandler {
    private final LogicInvoker logicInvoker;

    public LogicQueryHandler(LogicInvoker logicInvoker) {
        this.logicInvoker = logicInvoker;
    }

    @Override
    protected Statement handlerBefore(Statement statement, Assist assist, ToSQL toSQL, List<Invoker> invokerList, int life) throws AntlrException {
        QueryStatement queryStatement = (QueryStatement) statement;
        FromStatement fromStatement = queryStatement.getFromStatement();
        if (fromStatement != null) {
            LogicConditionUtil.inject(
                    assist,
                    logicInvoker,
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
