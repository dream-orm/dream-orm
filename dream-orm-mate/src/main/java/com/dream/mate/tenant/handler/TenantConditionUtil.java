package com.dream.mate.tenant.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.smt.*;
import com.dream.antlr.util.AntlrUtil;
import com.dream.mate.tenant.invoker.TenantGetInvoker;
import com.dream.mate.tenant.invoker.TenantInjectInvoker;
import com.dream.mate.util.MateUtil;
import com.dream.system.antlr.handler.scan.QueryScanHandler;
import com.dream.system.antlr.invoker.ScanInvoker;

/**
 * 为 SELECT/UPDATE/DELETE 构造租户条件的内部辅助。
 * 统一扫描主表和直接 JOIN，并根据连接类型把条件放入 WHERE 或 ON。
 */
final class TenantConditionUtil {
    private TenantConditionUtil() {
    }

    static void inject(
            Assist assist,
            TenantInjectInvoker tenantInjectInvoker,
            Statement owner,
            Statement mainTable,
            Statement joinList
    ) throws AntlrException {
        boolean qualifyMainColumn = !(
                (owner instanceof UpdateStatement
                        || owner instanceof DeleteStatement)
                        && mainTable instanceof SymbolStatement
                        && joinList == null
        );
        injectMainTable(
                assist,
                tenantInjectInvoker,
                owner,
                mainTable,
                qualifyMainColumn
        );
        injectJoins(
                assist,
                tenantInjectInvoker,
                owner,
                joinList
        );
    }

    private static void injectMainTable(
            Assist assist,
            TenantInjectInvoker tenantInjectInvoker,
            Statement owner,
            Statement mainTable,
            boolean qualifyColumn
    ) throws AntlrException {
        ScanInvoker.TableScanInfo tableScanInfo = scan(mainTable);
        if (tableScanInfo == null
                || !tenantInjectInvoker.isTenant(
                assist,
                tableScanInfo.getTable()
        )) {
            return;
        }
        String tenantColumn =
                tenantInjectInvoker.getTenantColumn(
                        tableScanInfo.getTable()
                );
        MateUtil.appendWhere(
                owner,
                condition(tableScanInfo, tenantColumn, qualifyColumn)
        );
    }

    private static void injectJoins(
            Assist assist,
            TenantInjectInvoker tenantInjectInvoker,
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
            if (tableScanInfo == null
                    || !tenantInjectInvoker.isTenant(
                    assist,
                    tableScanInfo.getTable()
            )) {
                continue;
            }
            String tenantColumn =
                    tenantInjectInvoker.getTenantColumn(
                            tableScanInfo.getTable()
                    );
            ConditionStatement condition =
                    condition(tableScanInfo, tenantColumn);
            if (MateUtil.isWhereJoin(join)) {
                // 逗号连接和没有 ON 的 CROSS JOIN 没有地方承载过滤条件。
                MateUtil.appendWhere(owner, condition);
            } else {
                MateUtil.appendJoinCondition(join, condition);
            }
        }
    }

    static ScanInvoker.TableScanInfo scan(Statement table) throws AntlrException {
        if (table == null) {
            return null;
        }
        return new QueryScanHandler(null).getTableScanInfo(table, true);
    }

    static ConditionStatement condition(
            ScanInvoker.TableScanInfo tableScanInfo,
            String tenantColumn
    ) {
        return condition(tableScanInfo, tenantColumn, true);
    }

    private static ConditionStatement condition(
            ScanInvoker.TableScanInfo tableScanInfo,
            String tenantColumn,
            boolean qualifyColumn
    ) {
        ConditionStatement conditionStatement = new ConditionStatement();
        if (qualifyColumn) {
            conditionStatement.setLeft(
                    AntlrUtil.listColumnStatement(
                            ".",
                            new SymbolStatement.SingleMarkStatement(
                                    tableScanInfo.getAlias()
                            ),
                            new SymbolStatement.SingleMarkStatement(
                                    tenantColumn
                            )
                    )
            );
        } else {
            conditionStatement.setLeft(
                    new SymbolStatement.SingleMarkStatement(
                            tenantColumn
                    )
            );
        }
        conditionStatement.setOper(new OperStatement.EQStatement());
        conditionStatement.setRight(
                tenantValue(tenantColumn)
        );
        return conditionStatement;
    }

    static Statement tenantValue(String tenantColumn) {
        return AntlrUtil.invokerStatement(
                TenantGetInvoker.FUNCTION,
                new SymbolStatement.LetterStatement(tenantColumn)
        );
    }
}
