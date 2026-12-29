package com.dream.mate.dynamic.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.FromStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.dynamic.invoker.DynamicInvoker;

import java.util.List;

/**
 * 动态表名查询处理器。
 * 在 FROM 节点渲染时替换主表和直接 JOIN 表名，并保留数据库、分区和别名结构。
 *
 * <p>处理器有意晚于 SELECT 列节点执行。这样 {@code @*()} 仍可按逻辑实体表和结果类型
 * 推导列，不会因为动态物理表未注册到 TableFactory 而得到空列；FROM 节点随后再输出
 * 动态表名。</p>
 */
public class DynamicQueryHandler extends AbstractHandler {

    private final DynamicInvoker dynamicInvoker;

    public DynamicQueryHandler(DynamicInvoker dynamicInvoker) {
        this.dynamicInvoker = dynamicInvoker;
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof FromStatement;
    }

    @Override
    protected Statement handlerBefore(Statement statement, Assist assist, ToSQL toSQL, List<Invoker> invokerList, int life) throws AntlrException {
        FromStatement fromStatement = (FromStatement) statement;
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
        return fromStatement;
    }
}
