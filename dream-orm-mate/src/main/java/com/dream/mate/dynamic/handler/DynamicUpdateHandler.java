package com.dream.mate.dynamic.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.UpdateStatement;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.dynamic.invoker.DynamicInvoker;

import java.util.List;

/**
 * 动态表名 UPDATE 处理器。
 * 替换目标表及多表 JOIN 中的真实表名，并保留别名与分区语法。
 */
public class DynamicUpdateHandler extends AbstractHandler {
    private DynamicInvoker dynamicInvoker;

    public DynamicUpdateHandler(DynamicInvoker dynamicInvoker) {
        this.dynamicInvoker = dynamicInvoker;
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof UpdateStatement;
    }

    @Override
    protected Statement handlerBefore(Statement statement, Assist assist, ToSQL toSQL, List<Invoker> invokerList, int life) throws AntlrException {
        UpdateStatement updateStatement = (UpdateStatement) statement;
        updateStatement.setTable(
                DynamicTableUtil.replace(
                        assist,
                        dynamicInvoker,
                        updateStatement.getTable()
                )
        );
        // 多表 UPDATE 的每个 JOIN 表都需要独立应用动态表名规则。
        DynamicTableUtil.replaceJoins(
                assist,
                dynamicInvoker,
                updateStatement.getJoinList()
        );
        return statement;
    }
}
