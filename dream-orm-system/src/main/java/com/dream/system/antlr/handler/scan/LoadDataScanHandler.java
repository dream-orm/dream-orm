package com.dream.system.antlr.handler.scan;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.smt.LoadDataStatement;
import com.dream.antlr.smt.Statement;
import com.dream.system.antlr.invoker.ScanInvoker;

/**
 * LOAD DATA INFILE 写入语句扫描器。
 * 将批量导入归一化为 INSERT 命令，并提取目标表及别名用于后续权限和处理链。
 */
public class LoadDataScanHandler extends AbstractHandler {
    private final ScanInvoker.ScanInfo scanInfo;

    public LoadDataScanHandler(ScanInvoker.ScanInfo scanInfo) {
        this.scanInfo = scanInfo;
    }

    @Override
    protected String handlerAfter(
            Statement statement,
            Assist assist,
            String sql,
            int life
    ) throws AntlrException {
        // LOAD DATA 在 ORM 链路中属于 INSERT 类写入，便于统一权限和变更记录。
        scanInfo.setCommand("INSERT");
        LoadDataStatement loadDataStatement =
                (LoadDataStatement) statement;
        ScanInvoker.TableScanInfo tableScanInfo =
                new QueryScanHandler(null).getTableScanInfo(
                        loadDataStatement.getTable(),
                        true
                );
        if (tableScanInfo != null) {
            scanInfo.add(tableScanInfo);
        }
        return super.handlerAfter(statement, assist, sql, life);
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof LoadDataStatement;
    }
}
