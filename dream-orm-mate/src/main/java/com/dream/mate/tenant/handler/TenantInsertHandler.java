package com.dream.mate.tenant.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.*;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.tenant.invoker.TenantInjectInvoker;

import java.util.List;

/**
 * 租户 INSERT 处理器。
 * 在普通 VALUES、INSERT SET、行别名和 INSERT ... SELECT 中补齐租户列与租户值。
 */
public class TenantInsertHandler extends AbstractHandler {
    private final TenantInjectInvoker tenantInjectInvoker;

    public TenantInsertHandler(TenantInjectInvoker tenantInjectInvoker) {
        this.tenantInjectInvoker = tenantInjectInvoker;
    }

    @Override
    protected Statement handlerBefore(Statement statement, Assist assist, ToSQL toSQL, List<Invoker> invokerList, int life) throws AntlrException {
        InsertStatement insertStatement = (InsertStatement) statement;
        Statement tableStatement = insertStatement.getTable();
        // PARTITION 会包住真实表节点，租户判断必须基于最内层表名。
        while (tableStatement instanceof TablePartitionStatement) {
            tableStatement =
                    ((TablePartitionStatement) tableStatement).getTable();
        }
        if (!(tableStatement instanceof SymbolStatement)) {
            return statement;
        }
        String table = ((SymbolStatement) tableStatement).getValue();
        if (!tenantInjectInvoker.isTenant(assist, table)) {
            return statement;
        }
        String tenantColumn = tenantInjectInvoker.getTenantColumn(table);
        Statement setStatement = insertStatement.getSetStatement();
        if (setStatement instanceof ListColumnStatement) {
            injectSetTenant(
                    (ListColumnStatement) setStatement,
                    tenantColumn
            );
            return statement;
        }
        if (!(insertStatement.getColumns() instanceof BraceStatement)) {
            throw new AntlrException(
                    "表" + table + "的租户INSERT必须显式指定列清单"
            );
        }
        Statement columnsStatement =
                ((BraceStatement) insertStatement.getColumns()).getStatement();
        if (!(columnsStatement instanceof ListColumnStatement)) {
            throw new AntlrException(
                    "表" + table + "的INSERT列清单格式不正确"
            );
        }
        ListColumnStatement columns =
                (ListColumnStatement) columnsStatement;
        if (columns.getColumnList().length == 0) {
            throw new AntlrException(
                    "表" + table + "的租户INSERT列清单不能为空"
            );
        }
        if (containsColumn(columns, tenantColumn)) {
            return statement;
        }
        Statement values = insertStatement.getValues();
        if (values instanceof InsertStatement.ValuesStatement) {
            injectValuesTenant(
                    insertStatement,
                    columns,
                    (InsertStatement.ValuesStatement) values,
                    tenantColumn,
                    table
            );
        } else if (values instanceof QueryStatement) {
            appendTenantSelect(
                    (QueryStatement) values,
                    tenantColumn,
                    table
            );
            columns.add(
                    new SymbolStatement.SingleMarkStatement(tenantColumn)
            );
        } else {
            throw new AntlrException(
                    "表" + table + "的租户INSERT暂不支持该写入来源"
            );
        }
        return statement;
    }

    private void injectSetTenant(
            ListColumnStatement setStatement,
            String tenantColumn
    ) {
        for (Statement assignment : setStatement.getColumnList()) {
            if (assignment instanceof ConditionStatement) {
                Statement left = ((ConditionStatement) assignment).getLeft();
                if (left instanceof SymbolStatement
                        && tenantColumn.equalsIgnoreCase(
                        ((SymbolStatement) left).getValue()
                )) {
                    return;
                }
            }
        }
        ConditionStatement conditionStatement = new ConditionStatement();
        conditionStatement.setLeft(
                new SymbolStatement.SingleMarkStatement(tenantColumn)
        );
        conditionStatement.setOper(new OperStatement.EQStatement());
        conditionStatement.setRight(
                TenantConditionUtil.tenantValue(tenantColumn)
        );
        setStatement.add(conditionStatement);
    }

    private void injectValuesTenant(
            InsertStatement insertStatement,
            ListColumnStatement columns,
            InsertStatement.ValuesStatement valuesStatement,
            String tenantColumn,
            String table
    ) throws AntlrException {
        Statement rowsStatement = valuesStatement.getStatement();
        if (!(rowsStatement instanceof ListColumnStatement)) {
            throw new AntlrException(
                    "表" + table + "的INSERT VALUES格式不正确"
            );
        }
        for (Statement row : ((ListColumnStatement) rowsStatement)
                .getColumnList()) {
            if (!(row instanceof BraceStatement)) {
                throw new AntlrException(
                        "表" + table + "的INSERT VALUES行格式不正确"
                );
            }
            Statement rowValues =
                    ((BraceStatement) row).getStatement();
            if (!(rowValues instanceof ListColumnStatement)) {
                throw new AntlrException(
                        "表" + table + "的INSERT VALUES列格式不正确"
                );
            }
            ((ListColumnStatement) rowValues).add(
                    TenantConditionUtil.tenantValue(tenantColumn)
            );
        }
        columns.add(new SymbolStatement.SingleMarkStatement(tenantColumn));
        appendRowAliasTenant(insertStatement, tenantColumn);
    }

    private void appendRowAliasTenant(
            InsertStatement insertStatement,
            String tenantColumn
    ) {
        if (!(insertStatement.getRowAlias()
                instanceof InsertStatement.RowAliasStatement)) {
            return;
        }
        InsertStatement.RowAliasStatement rowAlias =
                (InsertStatement.RowAliasStatement)
                        insertStatement.getRowAlias();
        if (!(rowAlias.getColumns() instanceof BraceStatement)) {
            return;
        }
        Statement aliasColumns =
                ((BraceStatement) rowAlias.getColumns()).getStatement();
        if (aliasColumns instanceof ListColumnStatement) {
            ((ListColumnStatement) aliasColumns).add(
                    new SymbolStatement.SingleMarkStatement(tenantColumn)
            );
        }
    }

    private void appendTenantSelect(
            QueryStatement queryStatement,
            String tenantColumn,
            String table
    ) throws AntlrException {
        validateSelectBranches(queryStatement, table);
        appendBranchTenant(queryStatement, tenantColumn);
        UnionStatement unionStatement = queryStatement.getUnionStatement();
        while (unionStatement != null) {
            Statement branch = unionStatement.getStatement();
            if (!(branch instanceof QueryStatement)) {
                throw new AntlrException(
                        "表" + table + "的INSERT SELECT集合运算格式不正确"
                );
            }
            QueryStatement branchQuery = (QueryStatement) branch;
            appendBranchTenant(branchQuery, tenantColumn);
            unionStatement = branchQuery.getUnionStatement();
        }
    }

    private void validateSelectBranches(
            QueryStatement queryStatement,
            String table
    ) throws AntlrException {
        validateBranch(queryStatement, table);
        UnionStatement unionStatement = queryStatement.getUnionStatement();
        while (unionStatement != null) {
            Statement branch = unionStatement.getStatement();
            if (!(branch instanceof QueryStatement)) {
                throw new AntlrException(
                        "表" + table + "的INSERT SELECT集合运算格式不正确"
                );
            }
            QueryStatement branchQuery = (QueryStatement) branch;
            validateBranch(branchQuery, table);
            unionStatement = branchQuery.getUnionStatement();
        }
    }

    private void validateBranch(
            QueryStatement queryStatement,
            String table
    ) throws AntlrException {
        SelectStatement selectStatement = queryStatement.getSelectStatement();
        if (selectStatement == null
                || selectStatement.getSelectList() == null) {
            throw new AntlrException(
                    "表" + table + "的INSERT SELECT缺少选择列"
            );
        }
        if (containsWildcard(selectStatement.getSelectList())) {
            throw new AntlrException(
                    "表" + table
                            + "的租户INSERT无法安全改写包含通配符的SELECT"
            );
        }
    }

    private void appendBranchTenant(
            QueryStatement queryStatement,
            String tenantColumn
    ) {
        SelectStatement selectStatement = queryStatement.getSelectStatement();
        ListColumnStatement selectList =
                selectStatement.getSelectList();
        selectList.add(
                TenantConditionUtil.tenantValue(tenantColumn)
        );
    }

    private boolean containsColumn(
            ListColumnStatement columns,
            String tenantColumn
    ) {
        for (Statement column : columns.getColumnList()) {
            if (column instanceof SymbolStatement
                    && tenantColumn.equalsIgnoreCase(
                    ((SymbolStatement) column).getValue()
            )) {
                return true;
            }
        }
        return false;
    }

    private boolean containsWildcard(Statement statement) {
        if (statement instanceof SymbolStatement) {
            return "*".equals(((SymbolStatement) statement).getValue());
        }
        if (statement instanceof OperStatement.STARStatement) {
            return true;
        }
        if (statement instanceof AliasStatement) {
            return containsWildcard(
                    ((AliasStatement) statement).getColumn()
            );
        }
        if (statement instanceof ListColumnStatement) {
            for (Statement column : ((ListColumnStatement) statement)
                    .getColumnList()) {
                if (containsWildcard(column)) {
                    return true;
                }
            }
        }
        return false;
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof InsertStatement;
    }
}
