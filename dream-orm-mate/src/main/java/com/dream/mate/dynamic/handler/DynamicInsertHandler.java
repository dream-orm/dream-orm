package com.dream.mate.dynamic.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.InsertStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.dynamic.invoker.DynamicInvoker;

import java.util.List;

/**
 * 动态表名 INSERT 处理器。
 * 在保留分区等外层语法节点的前提下替换真实写入表名。
 */
public class DynamicInsertHandler extends AbstractHandler {
    private DynamicInvoker dynamicInvoker;

    public DynamicInsertHandler(DynamicInvoker dynamicInvoker) {
        this.dynamicInvoker = dynamicInvoker;
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof InsertStatement;
    }

    @Override
    protected Statement handlerBefore(Statement statement, Assist assist, ToSQL toSQL, List<Invoker> invokerList, int life) throws AntlrException {
        InsertStatement insertStatement = (InsertStatement) statement;
        insertStatement.setTable(
                DynamicTableUtil.replace(
                        assist,
                        dynamicInvoker,
                        insertStatement.getTable()
                )
        );
        return statement;
    }
}
