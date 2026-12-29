package com.dream.mate.version.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.*;
import com.dream.antlr.sql.ToSQL;
import com.dream.antlr.util.AntlrUtil;
import com.dream.mate.util.MateUtil;
import com.dream.mate.version.invoker.CurVersionGetInvoker;
import com.dream.mate.version.invoker.NextVersionGetInvoker;
import com.dream.mate.version.invoker.VersionInvoker;
import com.dream.system.antlr.handler.scan.QueryScanHandler;
import com.dream.system.antlr.invoker.ScanInvoker;

import java.util.List;

/**
 * 乐观锁版本更新处理器。
 * 在 UPDATE 中递增版本列并追加旧版本条件，多表场景使用表别名限定版本字段。
 */
public class VersionUpdateHandler extends AbstractHandler {
    private VersionInvoker versionInvoker;

    public VersionUpdateHandler(VersionInvoker versionInvoker) {
        this.versionInvoker = versionInvoker;
    }

    @Override
    protected Statement handlerBefore(Statement statement, Assist assist, ToSQL toSQL, List<Invoker> invokerList, int life) throws AntlrException {
        UpdateStatement updateStatement = (UpdateStatement) statement;
        // 通过扫描器取得真实表名及别名，以兼容分区、别名和多表 UPDATE。
        ScanInvoker.TableScanInfo tableScanInfo = new QueryScanHandler(null)
                .getTableScanInfo(updateStatement.getTable(), true);
        if (tableScanInfo == null) {
            return statement;
        }
        String table = tableScanInfo.getTable();
        if (versionInvoker.isVersion(assist, table)) {
            ListColumnStatement columnStatement = (ListColumnStatement) updateStatement.getConditionList();
            Statement[] columnList = columnStatement.getColumnList();
            String versionColumn = versionInvoker.getVersionColumn();
            int i = 0;
            for (; i < columnList.length; i++) {
                Statement column = columnList[i];
                ConditionStatement conditionStatement = (ConditionStatement) column;
                Statement left = conditionStatement.getLeft();
                if (isMainVersionColumn(
                        left,
                        updateStatement,
                        tableScanInfo,
                        versionColumn
                )) {
                    conditionStatement.setRight(AntlrUtil.invokerStatement(NextVersionGetInvoker.FUNCTION));
                    break;
                }
            }
            if (i == columnList.length) {
                ConditionStatement versionConditionStatement = new ConditionStatement();
                versionConditionStatement.setLeft(
                        qualifiedColumn(
                                updateStatement,
                                tableScanInfo,
                                versionColumn
                        )
                );
                versionConditionStatement.setOper(new OperStatement.EQStatement());
                versionConditionStatement.setRight(AntlrUtil.invokerStatement(NextVersionGetInvoker.FUNCTION));
                columnStatement.add(versionConditionStatement);
            }
            ConditionStatement whereConditionStatement = new ConditionStatement();
            whereConditionStatement.setLeft(
                    qualifiedColumn(
                            updateStatement,
                            tableScanInfo,
                            versionInvoker.getVersionColumn()
                    )
            );
            whereConditionStatement.setOper(new OperStatement.EQStatement());
            whereConditionStatement.setRight(AntlrUtil.invokerStatement(CurVersionGetInvoker.FUNCTION));
            WhereStatement whereStatement = (WhereStatement) updateStatement.getWhere();
            if (whereStatement == null) {
                whereStatement = new WhereStatement();
                whereStatement.setStatement(whereConditionStatement);
                updateStatement.setWhere(whereStatement);
            } else {
                MateUtil.appendWhere(whereStatement, whereConditionStatement);
            }
            return updateStatement;
        }
        return statement;
    }

    private boolean isMainVersionColumn(
            Statement statement,
            UpdateStatement updateStatement,
            ScanInvoker.TableScanInfo tableScanInfo,
            String versionColumn
    ) {
        if (!versionColumn.equalsIgnoreCase(columnName(statement))) {
            return false;
        }
        if (!(statement instanceof ListColumnStatement)) {
            return updateStatement.getJoinList() == null;
        }
        String qualifier = columnQualifier(statement);
        return qualifier != null
                && (qualifier.equalsIgnoreCase(tableScanInfo.getAlias())
                || qualifier.equalsIgnoreCase(tableScanInfo.getTable()));
    }

    private String columnName(Statement statement) {
        if (statement instanceof SymbolStatement) {
            return ((SymbolStatement) statement).getValue();
        }
        if (statement instanceof ListColumnStatement) {
            Statement[] columnList =
                    ((ListColumnStatement) statement).getColumnList();
            // 限定列名的最后一段才是真实列名，例如 t.version 或 schema.t.version。
            if (columnList.length > 0
                    && columnList[columnList.length - 1]
                    instanceof SymbolStatement) {
                return ((SymbolStatement) columnList[columnList.length - 1])
                        .getValue();
            }
        }
        return null;
    }

    private String columnQualifier(Statement statement) {
        if (!(statement instanceof ListColumnStatement)) {
            return null;
        }
        Statement[] columnList =
                ((ListColumnStatement) statement).getColumnList();
        if (columnList.length < 2
                || !(columnList[columnList.length - 2]
                instanceof SymbolStatement)) {
            return null;
        }
        return ((SymbolStatement)
                columnList[columnList.length - 2]).getValue();
    }

    private Statement qualifiedColumn(
            UpdateStatement updateStatement,
            ScanInvoker.TableScanInfo tableScanInfo,
            String column
    ) {
        if (updateStatement.getTable() instanceof SymbolStatement
                && updateStatement.getJoinList() == null) {
            return new SymbolStatement.LetterStatement(column);
        }
        // 多表场景必须限定版本列，避免与 JOIN 表的同名列冲突。
        return AntlrUtil.listColumnStatement(
                ".",
                new SymbolStatement.SingleMarkStatement(tableScanInfo.getAlias()),
                new SymbolStatement.SingleMarkStatement(column)
        );
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof UpdateStatement;
    }
}
