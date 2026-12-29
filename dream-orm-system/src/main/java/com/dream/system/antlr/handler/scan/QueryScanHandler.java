package com.dream.system.antlr.handler.scan;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.handler.Handler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.*;
import com.dream.antlr.sql.ToNativeSQL;
import com.dream.antlr.sql.ToSQL;
import com.dream.system.antlr.invoker.ScanInvoker;

import java.util.List;


/**
 * SELECT 查询表扫描处理器。
 * 在 SQL 渲染前收集 FROM、JOIN、子查询和派生表信息，并支持从复杂表节点解析真实表名与别名。
 */
public class QueryScanHandler extends AbstractHandler {
    private final FromScanHandler fromScanHandler = new FromScanHandler(this);
    private final JoinScanHandler joinScanHandler = new JoinScanHandler(this);
    private final ScanInvoker.ScanInfo scanInfo;
    private final ToSQL toSQL = new ToNativeSQL();

    public QueryScanHandler(ScanInvoker.ScanInfo scanInfo) {
        this.scanInfo = scanInfo;
    }

    @Override
    protected Statement handlerBefore(
            Statement statement,
            Assist assist,
            ToSQL toSQL,
            List<Invoker> invokerList,
            int life
    ) throws AntlrException {
        // SELECT 列表中的 @*() 需要先知道 FROM/JOIN 对应的表信息。
        // 查询按 SELECT、FROM 顺序渲染，因此在此预扫描当前查询直接引用的表。
        FromStatement fromStatement =
                ((QueryStatement) statement).getFromStatement();
        if (fromStatement != null) {
            scanStatement(fromStatement.getMainTable(), true);
            if (fromStatement.getJoinList() instanceof ListColumnStatement) {
                for (Statement join : ((ListColumnStatement) fromStatement.getJoinList())
                        .getColumnList()) {
                    if (join instanceof JoinStatement) {
                        scanStatement(
                                ((JoinStatement) join).getJoinTable(),
                                false
                        );
                    }
                }
            }
        }
        return statement;
    }

    @Override
    protected String handlerAfter(Statement statement, Assist assist, String sql, int life) throws AntlrException {
        scanInfo.setCommand("QUERY");
        return super.handlerAfter(statement, assist, sql, life);
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof QueryStatement;
    }

    @Override
    protected Handler[] handlerBound() {
        return new Handler[]{fromScanHandler, joinScanHandler};
    }

    public ScanInvoker.TableScanInfo getTableScanInfo(Statement statement, boolean master) throws AntlrException {
        String database = null;
        String table = null;
        String alias = null;
        if (statement instanceof AliasStatement) {
            AliasStatement aliasStatement = (AliasStatement) statement;
            statement = aliasStatement.getColumn();
            Statement aliasNode = aliasStatement.getAlias();
            alias = aliasNode instanceof SymbolStatement
                    ? ((SymbolStatement) aliasNode).getValue()
                    : toSQL.toStr(aliasNode, null, null);
        }
        while (statement instanceof TablePartitionStatement) {
            statement = ((TablePartitionStatement) statement).getTable();
        }
        if (statement instanceof ListColumnStatement) {
            Statement[] columnList = ((ListColumnStatement) statement).getColumnList();
            database = ((SymbolStatement) columnList[columnList.length - 2]).getValue();
            table = ((SymbolStatement) columnList[columnList.length - 1]).getValue();
        } else if (statement instanceof SymbolStatement) {
            table = ((SymbolStatement) statement).getValue();
        }
        if (table != null) {
            return new ScanInvoker.TableScanInfo(database, table, alias, master);
        }
        return null;
    }

    public void scanStatement(Statement statement, boolean master) throws AntlrException {
        ScanInvoker.TableScanInfo tableScanInfo = getTableScanInfo(statement, master);
        if (tableScanInfo != null) {
            scanInfo.add(tableScanInfo);
        }
    }

    /**
     * FROM 主表扫描处理器。
     * 将 FROM 中直接引用的主表作为查询主表加入扫描结果。
     */
    static class FromScanHandler extends AbstractHandler {
        private final QueryScanHandler queryScanHandler;

        public FromScanHandler(QueryScanHandler queryScanHandler) {
            this.queryScanHandler = queryScanHandler;
        }

        @Override
        protected String handlerAfter(Statement statement, Assist assist, String sql, int life) throws AntlrException {
            FromStatement fromStatement = (FromStatement) statement;
            queryScanHandler.scanStatement(fromStatement.getMainTable(), true);
            return super.handlerAfter(statement, assist, sql, life);
        }

        @Override
        protected boolean interest(Statement statement, Assist assist) {
            return statement instanceof FromStatement;
        }
    }

    /**
     * JOIN 表扫描处理器。
     * 将连接右侧引用的表作为非主表加入扫描结果。
     */
    static class JoinScanHandler extends AbstractHandler {
        QueryScanHandler queryScanHandler;

        public JoinScanHandler(QueryScanHandler queryScanHandler) {
            this.queryScanHandler = queryScanHandler;
        }

        @Override
        protected String handlerAfter(Statement statement, Assist assist, String sql, int life) throws AntlrException {
            JoinStatement joinStatement = (JoinStatement) statement;
            queryScanHandler.scanStatement(joinStatement.getJoinTable(), false);
            return super.handlerAfter(statement, assist, sql, life);
        }

        @Override
        protected boolean interest(Statement statement, Assist assist) {
            return statement instanceof JoinStatement;
        }
    }
}
