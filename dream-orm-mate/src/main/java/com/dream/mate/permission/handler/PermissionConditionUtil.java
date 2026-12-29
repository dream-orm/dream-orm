package com.dream.mate.permission.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.smt.*;
import com.dream.antlr.util.AntlrUtil;
import com.dream.mate.permission.invoker.PermissionGetInvoker;
import com.dream.mate.permission.invoker.PermissionInjectInvoker;
import com.dream.mate.util.MateUtil;
import com.dream.system.antlr.handler.scan.QueryScanHandler;
import com.dream.system.antlr.invoker.ScanInvoker;

/**
 * 为 SELECT、UPDATE、DELETE 统一注入数据权限条件。
 * 权限 SQL 始终作为整体加括号，避免其中的 OR 改变外层条件优先级。
 */
final class PermissionConditionUtil {
    private PermissionConditionUtil() {
    }

    static void inject(
            Assist assist,
            PermissionInjectInvoker permissionInjectInvoker,
            Statement owner,
            Statement mainTable,
            Statement joinList
    ) throws AntlrException {
        injectMainTable(
                assist,
                permissionInjectInvoker,
                owner,
                mainTable
        );
        injectJoins(
                assist,
                permissionInjectInvoker,
                owner,
                joinList
        );
    }

    private static void injectMainTable(
            Assist assist,
            PermissionInjectInvoker permissionInjectInvoker,
            Statement owner,
            Statement mainTable
    ) throws AntlrException {
        ScanInvoker.TableScanInfo tableScanInfo = scan(mainTable);
        if (tableScanInfo == null) {
            return;
        }
        Statement condition = permissionCondition(
                assist,
                permissionInjectInvoker,
                tableScanInfo
        );
        if (condition != null) {
            MateUtil.appendWhere(owner, condition);
        }
    }

    private static void injectJoins(
            Assist assist,
            PermissionInjectInvoker permissionInjectInvoker,
            Statement owner,
            Statement joinList
    ) throws AntlrException {
        if (!(joinList instanceof ListColumnStatement)) {
            return;
        }
        for (Statement statement
                : ((ListColumnStatement) joinList).getColumnList()) {
            if (!(statement instanceof JoinStatement)) {
                continue;
            }
            JoinStatement join = (JoinStatement) statement;
            ScanInvoker.TableScanInfo tableScanInfo =
                    scan(join.getJoinTable());
            if (tableScanInfo == null) {
                continue;
            }
            Statement condition = permissionCondition(
                    assist,
                    permissionInjectInvoker,
                    tableScanInfo
            );
            if (condition == null) {
                continue;
            }
            if (MateUtil.isWhereJoin(join)) {
                MateUtil.appendWhere(owner, condition);
            } else {
                MateUtil.appendJoinCondition(join, condition);
            }
        }
    }

    private static Statement permissionCondition(
            Assist assist,
            PermissionInjectInvoker permissionInjectInvoker,
            ScanInvoker.TableScanInfo tableScanInfo
    ) throws AntlrException {
        String table = tableScanInfo.getTable();
        if (!permissionInjectInvoker.isPermissionInject(assist, table)) {
            return null;
        }
        InvokerStatement invokerStatement = AntlrUtil.invokerStatement(
                PermissionGetInvoker.FUNCTION,
                new SymbolStatement.LetterStatement(table),
                new SymbolStatement.LetterStatement(
                        tableScanInfo.getAlias()
                )
        );
        BraceStatement condition = new BraceStatement();
        condition.setStatement(invokerStatement);
        return condition;
    }

    private static ScanInvoker.TableScanInfo scan(Statement table)
            throws AntlrException {
        if (table == null) {
            return null;
        }
        return new QueryScanHandler(null).getTableScanInfo(table, true);
    }
}
