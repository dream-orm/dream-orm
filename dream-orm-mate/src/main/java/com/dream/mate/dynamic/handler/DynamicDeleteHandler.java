package com.dream.mate.dynamic.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.DeleteStatement;
import com.dream.antlr.smt.FromStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.dynamic.invoker.DynamicInvoker;

import java.util.List;

/**
 * 动态表名 DELETE 处理器。
 * 替换删除目标及 FROM/JOIN 中的真实表名，同时保留分区和别名包装。
 */
public class DynamicDeleteHandler extends AbstractHandler {
    private DynamicInvoker dynamicInvoker;

    public DynamicDeleteHandler(DynamicInvoker dynamicInvoker) {
        this.dynamicInvoker = dynamicInvoker;
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof DeleteStatement;
    }

    @Override
    protected Statement handlerBefore(Statement statement, Assist assist, ToSQL toSQL, List<Invoker> invokerList, int life) throws AntlrException {
        DeleteStatement deleteStatement = (DeleteStatement) statement;
        if (deleteStatement.getTableReferences() instanceof FromStatement) {
            // 多表 DELETE 的删除目标与 FROM/JOIN 引用可能不同，需分别替换。
            FromStatement references =
                    (FromStatement) deleteStatement.getTableReferences();
            references.setMainTable(
                    DynamicTableUtil.replace(
                            assist,
                            dynamicInvoker,
                            references.getMainTable()
                    )
            );
            deleteStatement.setTable(references.getMainTable());
            DynamicTableUtil.replaceJoins(
                    assist,
                    dynamicInvoker,
                    references.getJoinList()
            );
        } else {
            deleteStatement.setTable(
                    DynamicTableUtil.replace(
                            assist,
                            dynamicInvoker,
                            deleteStatement.getTable()
                    )
            );
        }
        return statement;
    }
}
