package com.dream.antlr.smt;

/**
 * INSERT 语句 AST。
 * 覆盖列清单、VALUES/SELECT/SET 写入形式、MySQL 修饰符、行别名和 ON DUPLICATE KEY UPDATE。
 */
public class InsertStatement extends Statement {
    private Statement hint;
    private String priority;
    private boolean ignore = false;
    private Statement table;
    private Statement columns;
    private Statement values;
    private Statement setStatement;
    private Statement rowAlias;
    private Statement upsert;

    public String getPriority() {
        return priority;
    }

    public void setPriority(String priority) {
        this.priority = priority;
    }

    public Statement getHint() {
        return hint;
    }

    public void setHint(Statement hint) {
        this.hint = hint;
    }

    public Statement getTable() {
        return table;
    }

    public void setTable(Statement table) {
        this.table = table;
    }

    public Statement getColumns() {
        return columns;
    }

    public void setColumns(Statement columns) {
        this.columns = columns;
    }

    public Statement getValues() {
        return values;
    }

    public void setValues(Statement values) {
        this.values = values;
    }

    public Statement getSetStatement() {
        return setStatement;
    }

    public void setSetStatement(Statement setStatement) {
        this.setStatement = setStatement;
    }

    public Statement getRowAlias() {
        return rowAlias;
    }

    public void setRowAlias(Statement rowAlias) {
        this.rowAlias = rowAlias;
    }

    public Statement getUpsert() {
        return upsert;
    }

    public void setUpsert(Statement upsert) {
        this.upsert = upsert;
    }

    public boolean isIgnore() {
        return ignore;
    }

    public void setIgnore(boolean ignore) {
        this.ignore = ignore;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(hint, table, columns, values, setStatement, rowAlias, upsert);
    }

    @Override
    public InsertStatement clone() {
        InsertStatement insertStatement = (InsertStatement) super.clone();
        insertStatement.setHint(clone(hint));
        insertStatement.setTable(clone(table));
        insertStatement.setColumns(clone(columns));
        insertStatement.setValues(clone(values));
        insertStatement.setSetStatement(clone(setStatement));
        insertStatement.setRowAlias(clone(rowAlias));
        insertStatement.setUpsert(clone(upsert));
        insertStatement.setPriority(priority);
        insertStatement.setIgnore(ignore);
        return insertStatement;
    }

    /**
     * INSERT VALUES 数据区 AST，保存一行或多行值列表。
     */
    public static class ValuesStatement extends Statement {
        private Statement statement;

        public Statement getStatement() {
            return statement;
        }

        public void setStatement(Statement statement) {
            this.statement = statement;
        }

        @Override
        protected Boolean isNeedInnerCache() {
            return isNeedInnerCache(statement);
        }

        @Override
        public ValuesStatement clone() {
            ValuesStatement valuesStatement = (ValuesStatement) super.clone();
            valuesStatement.setStatement(clone(statement));
            return valuesStatement;
        }
    }

    /**
     * ON DUPLICATE KEY UPDATE 子句 AST。
     */
    public static class DuplicateKeyUpdateStatement extends Statement {
        private Statement conditionList;

        public Statement getConditionList() {
            return conditionList;
        }

        public void setConditionList(Statement conditionList) {
            this.conditionList = conditionList;
        }

        @Override
        protected Boolean isNeedInnerCache() {
            return isNeedInnerCache(conditionList);
        }

        @Override
        public DuplicateKeyUpdateStatement clone() {
            DuplicateKeyUpdateStatement duplicateKeyUpdateStatement =
                    (DuplicateKeyUpdateStatement) super.clone();
            duplicateKeyUpdateStatement.setConditionList(clone(conditionList));
            return duplicateKeyUpdateStatement;
        }
    }

    /**
     * MySQL VALUES(column) 引用表达式 AST。
     */
    public static class ValuesReferenceStatement extends Statement {
        private Statement column;

        public Statement getColumn() {
            return column;
        }

        public void setColumn(Statement column) {
            this.column = column;
        }

        @Override
        protected Boolean isNeedInnerCache() {
            return isNeedInnerCache(column);
        }

        @Override
        public ValuesReferenceStatement clone() {
            ValuesReferenceStatement valuesReferenceStatement =
                    (ValuesReferenceStatement) super.clone();
            valuesReferenceStatement.setColumn(clone(column));
            return valuesReferenceStatement;
        }
    }

    /**
     * MySQL 8 INSERT 行别名 AST。
     * 保存 AS row_alias 及可选的行别名列清单。
     */
    public static class RowAliasStatement extends Statement {
        private Statement alias;
        private Statement columns;

        public Statement getAlias() {
            return alias;
        }

        public void setAlias(Statement alias) {
            this.alias = alias;
        }

        public Statement getColumns() {
            return columns;
        }

        public void setColumns(Statement columns) {
            this.columns = columns;
        }

        @Override
        protected Boolean isNeedInnerCache() {
            return isNeedInnerCache(alias, columns);
        }

        @Override
        public RowAliasStatement clone() {
            RowAliasStatement rowAliasStatement = (RowAliasStatement) super.clone();
            rowAliasStatement.setAlias(clone(alias));
            rowAliasStatement.setColumns(clone(columns));
            return rowAliasStatement;
        }
    }
}
