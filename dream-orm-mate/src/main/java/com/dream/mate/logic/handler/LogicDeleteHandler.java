package com.dream.mate.logic.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.expr.OperExpr;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.*;
import com.dream.antlr.sql.ToSQL;
import com.dream.antlr.util.AntlrUtil;
import com.dream.mate.logic.bean.LogicField;
import com.dream.mate.logic.invoker.LogicInvoker;
import com.dream.system.antlr.handler.scan.QueryScanHandler;
import com.dream.system.antlr.invoker.ScanInvoker;

import java.util.List;

/**
 * 逻辑删除处理器。
 * 将符合条件的 DELETE 改写为更新逻辑删除列的单表 UPDATE，并保留原有条件、排序和分页。
 */
public class LogicDeleteHandler extends AbstractHandler {
    private final LogicInvoker logicInvoker;

    public LogicDeleteHandler(LogicInvoker logicInvoker) {
        this.logicInvoker = logicInvoker;
    }

    @Override
    protected Statement handlerBefore(Statement statement, Assist assist, ToSQL toSQL, List<Invoker> invokerList, int life) throws AntlrException {
        DeleteStatement deleteStatement = (DeleteStatement) statement;
        // 通过扫描器解析分区和别名，避免把复杂表节点误当成裸表名。
        ScanInvoker.TableScanInfo tableScanInfo = new QueryScanHandler(null)
                .getTableScanInfo(deleteStatement.getTable(), true);
        if (tableScanInfo == null) {
            return statement;
        }
        String table = tableScanInfo.getTable();
        if (logicInvoker.isLogicDelete(assist, table)) {
            // 多表 DELETE 无法用一条单表 UPDATE 等价改写。
            if (deleteStatement.getTargetList() != null) {
                throw new AntlrException("逻辑删除暂不支持多表DELETE");
            }
            ConditionStatement conditionStatement = new ConditionStatement();
            conditionStatement.setLeft(
                    new SymbolStatement.SingleMarkStatement(
                            logicInvoker.getLogicColumn(table)
                    )
            );
            conditionStatement.setOper(new OperStatement.EQStatement());
            conditionStatement.setRight(new SymbolStatement.LetterStatement(logicInvoker.getDeletedValue()));
            ListColumnStatement columnStatements = new ListColumnStatement(",");
            List<LogicField> logicFields = logicInvoker.logicFields(assist, table);
            ConditionStatement[] conditionStatements;
            if (logicFields != null && !logicFields.isEmpty()) {
                conditionStatements = new ConditionStatement[logicFields.size() + 1];
                conditionStatements[0] = conditionStatement;
                for (int i = 0; i < logicFields.size(); i++) {
                    LogicField logicField = logicFields.get(i);
                    Statement valueStatement = new OperExpr(new ExprReader(logicField.getValue()), null).expr();
                    conditionStatements[i + 1] = AntlrUtil.conditionStatement(new SymbolStatement.SingleMarkStatement(logicField.getColumn()), new OperStatement.EQStatement(), valueStatement);
                }
            } else {
                conditionStatements = new ConditionStatement[1];
                conditionStatements[0] = conditionStatement;
            }
            columnStatements.add(conditionStatements);
            // 逻辑删除转为 UPDATE，并保留原 DELETE 的修饰符、排序和分页。
            UpdateStatement updateStatement = new UpdateStatement();
            updateStatement.setLowPriority(deleteStatement.isLowPriority());
            updateStatement.setIgnore(deleteStatement.isIgnore());
            updateStatement.setConditionList(columnStatements);
            updateStatement.setTable(deleteStatement.getTable());
            updateStatement.setWhere(deleteStatement.getWhere());
            updateStatement.setOrder(deleteStatement.getOrder());
            updateStatement.setLimit(deleteStatement.getLimit());
            deleteStatement.setActualStatement(updateStatement);
            return updateStatement;
        }
        return statement;
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof DeleteStatement;
    }

}
