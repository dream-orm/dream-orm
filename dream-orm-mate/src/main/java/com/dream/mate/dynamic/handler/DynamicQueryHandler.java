package com.dream.mate.dynamic.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.FromStatement;
import com.dream.antlr.smt.QueryStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.dynamic.invoker.DynamicInvoker;

import java.util.List;

/**
 * 动态表名查询处理器。
 * 在查询根节点替换主表和直接 JOIN 表名，并保留数据库、分区和别名结构。
 */
public class DynamicQueryHandler extends AbstractHandler {

    private final DynamicInvoker dynamicInvoker;

    public DynamicQueryHandler(DynamicInvoker dynamicInvoker) {
        this.dynamicInvoker = dynamicInvoker;
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof QueryStatement;
    }

    @Override
    protected Statement handlerBefore(Statement statement, Assist assist, ToSQL toSQL, List<Invoker> invokerList, int life) throws AntlrException {
        QueryStatement queryStatement = (QueryStatement) statement;
        FromStatement fromStatement = queryStatement.getFromStatement();
        if (fromStatement != null) {
            fromStatement.setMainTable(
                    DynamicTableUtil.replace(
                            assist,
                            dynamicInvoker,
                            fromStatement.getMainTable()
                    )
            );
            DynamicTableUtil.replaceJoins(
                    assist,
                    dynamicInvoker,
                    fromStatement.getJoinList()
            );
        }
        return queryStatement;
    }
}
