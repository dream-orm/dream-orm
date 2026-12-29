package com.dream.system.antlr.handler.scan;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.smt.JoinStatement;
import com.dream.antlr.smt.ListColumnStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.UpdateStatement;
import com.dream.system.antlr.invoker.ScanInvoker;

/**
 * UPDATE 数据表扫描处理器。
 * 收集更新目标表及多表 JOIN 引用，供后续权限检查和 SQL 改写使用。
 */
public class UpdateScanHandler extends AbstractHandler {
    private final ScanInvoker.ScanInfo scanInfo;

    public UpdateScanHandler(ScanInvoker.ScanInfo scanInfo) {
        this.scanInfo = scanInfo;
    }

    @Override
    protected String handlerAfter(Statement statement, Assist assist, String sql, int life) throws AntlrException {
        scanInfo.setCommand("UPDATE");
        UpdateStatement updateStatement = (UpdateStatement) statement;
        Statement table = updateStatement.getTable();
        ScanInvoker.TableScanInfo tableScanInfo =
                new QueryScanHandler(null).getTableScanInfo(table, true);
        if (tableScanInfo != null) {
            scanInfo.add(tableScanInfo);
        }
        if (updateStatement.getJoinList() instanceof ListColumnStatement) {
            for (Statement join : ((ListColumnStatement) updateStatement.getJoinList())
                    .getColumnList()) {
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
        return super.handlerAfter(statement, assist, sql, life);
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof UpdateStatement;
    }
}
