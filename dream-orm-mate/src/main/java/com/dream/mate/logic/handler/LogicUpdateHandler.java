package com.dream.mate.logic.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.UpdateStatement;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.logic.invoker.LogicInvoker;

import java.util.List;

/**
 * 逻辑更新处理器。
 * 为逻辑删除表的 UPDATE 追加未删除条件，并在多表或别名场景下正确限定逻辑列。
 */
public class LogicUpdateHandler extends AbstractHandler {
    private final LogicInvoker logicInvoker;

    public LogicUpdateHandler(LogicInvoker logicInvoker) {
        this.logicInvoker = logicInvoker;
    }

    @Override
    protected Statement handlerBefore(Statement statement, Assist assist, ToSQL toSQL, List<Invoker> invokerList, int life) throws AntlrException {
        UpdateStatement updateStatement = (UpdateStatement) statement;
        LogicConditionUtil.inject(
                assist,
                logicInvoker,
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
