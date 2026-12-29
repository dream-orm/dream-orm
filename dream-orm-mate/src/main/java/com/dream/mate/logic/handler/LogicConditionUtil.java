package com.dream.mate.logic.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.smt.*;
import com.dream.antlr.util.AntlrUtil;
import com.dream.mate.logic.invoker.LogicInvoker;
import com.dream.mate.util.MateUtil;
import com.dream.system.antlr.handler.scan.QueryScanHandler;
import com.dream.system.antlr.invoker.ScanInvoker;

/**
 * 为逻辑删除查询和更新统一注入未删除条件。
 * 主表条件写入 WHERE，显式 JOIN 写入 ON，逗号连接和无 ON 的 CROSS JOIN 写入 WHERE。
 */
final class LogicConditionUtil {
    private LogicConditionUtil() {
    }

    static void inject(
            Assist assist,
            LogicInvoker logicInvoker,
            Statement owner,
            Statement mainTable,
            Statement joinList
    ) throws AntlrException {
        injectMainTable(
                assist,
                logicInvoker,
                owner,
                mainTable,
                joinList
        );
        injectJoins(
                assist,
                logicInvoker,
                owner,
                joinList
        );
    }

    private static void injectMainTable(
            Assist assist,
            LogicInvoker logicInvoker,
            Statement owner,
            Statement mainTable,
            Statement joinList
    ) throws AntlrException {
        ScanInvoker.TableScanInfo tableScanInfo =
                scan(mainTable);
        if (tableScanInfo == null
                || !logicInvoker.isLogicDelete(
                assist,
                tableScanInfo.getTable()
        )) {
            return;
        }
        boolean qualifyColumn = !(
                owner instanceof UpdateStatement
                        && mainTable instanceof SymbolStatement
                        && joinList == null
        );
        MateUtil.appendWhere(
                owner,
                condition(
                        tableScanInfo,
                        logicInvoker.getLogicColumn(
                                tableScanInfo.getTable()
                        ),
                        logicInvoker.getNormalValue(),
                        qualifyColumn
                )
        );
    }

    private static void injectJoins(
            Assist assist,
            LogicInvoker logicInvoker,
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
                    || !logicInvoker.isLogicDelete(
                    assist,
                    tableScanInfo.getTable()
            )) {
                continue;
            }
            ConditionStatement condition = condition(
                    tableScanInfo,
                    logicInvoker.getLogicColumn(
                            tableScanInfo.getTable()
                    ),
                    logicInvoker.getNormalValue(),
                    true
            );
            if (MateUtil.isWhereJoin(join)) {
                MateUtil.appendWhere(owner, condition);
            } else {
                MateUtil.appendJoinCondition(join, condition);
            }
        }
    }

    private static ScanInvoker.TableScanInfo scan(Statement table)
            throws AntlrException {
        if (table == null) {
            return null;
        }
        return new QueryScanHandler(null).getTableScanInfo(table, true);
    }

    private static ConditionStatement condition(
            ScanInvoker.TableScanInfo tableScanInfo,
            String logicColumn,
            String normalValue,
            boolean qualifyColumn
    ) {
        ConditionStatement conditionStatement = new ConditionStatement();
        Statement left;
        if (qualifyColumn) {
            left = AntlrUtil.listColumnStatement(
                    ".",
                    new SymbolStatement.SingleMarkStatement(
                            tableScanInfo.getAlias()
                    ),
                    new SymbolStatement.SingleMarkStatement(logicColumn)
            );
        } else {
            left = new SymbolStatement.SingleMarkStatement(logicColumn);
        }
        conditionStatement.setLeft(left);
        conditionStatement.setOper(new OperStatement.EQStatement());
        conditionStatement.setRight(
                new SymbolStatement.LetterStatement(normalValue)
        );
        return conditionStatement;
    }
}
