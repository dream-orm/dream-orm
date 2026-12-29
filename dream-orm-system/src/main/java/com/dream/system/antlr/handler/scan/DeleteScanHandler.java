package com.dream.system.antlr.handler.scan;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.smt.*;
import com.dream.system.antlr.invoker.ScanInvoker;

/**
 * DELETE 数据表扫描处理器。
 * 收集删除目标、FROM 主表及多表 JOIN 引用的表和别名，供权限、租户和动态表处理链使用。
 */
public class DeleteScanHandler extends AbstractHandler {
    private final ScanInvoker.ScanInfo scanInfo;

    public DeleteScanHandler(ScanInvoker.ScanInfo scanInfo) {
        this.scanInfo = scanInfo;
    }

    @Override
    protected String handlerAfter(Statement statement, Assist assist, String sql, int life) throws AntlrException {
        scanInfo.setCommand("DELETE");
        DeleteStatement deleteStatement = (DeleteStatement) statement;
        Statement table = deleteStatement.getTable();
        ScanInvoker.TableScanInfo tableScanInfo =
                new QueryScanHandler(null).getTableScanInfo(table, true);
        if (tableScanInfo != null) {
            scanInfo.add(tableScanInfo);
        }
        if (deleteStatement.getTableReferences() instanceof FromStatement) {
            Statement joinList =
                    ((FromStatement) deleteStatement.getTableReferences()).getJoinList();
            if (joinList instanceof ListColumnStatement) {
                for (Statement join : ((ListColumnStatement) joinList).getColumnList()) {
                    if (join instanceof JoinStatement) {
                        ScanInvoker.TableScanInfo joinScanInfo =
                                new QueryScanHandler(null).getTableScanInfo(
                                        ((JoinStatement) join).getJoinTable(),
                                        false
                                );
                        if (joinScanInfo != null) {
                            scanInfo.add(joinScanInfo);
                        }
                    }
                }
            }
        }
        return super.handlerAfter(statement, assist, sql, life);
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof DeleteStatement;
    }
}
