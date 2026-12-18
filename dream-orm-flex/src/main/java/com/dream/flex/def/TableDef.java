package com.dream.flex.def;

import com.dream.antlr.smt.*;
import com.dream.util.exception.DreamRunTimeException;

/**
 * Flex 表引用。
 * 表示一个物理表及其可选别名，可参与 FROM、JOIN、UPDATE 和 DELETE 构造。
 */
public class TableDef {
    private AliasStatement statement;
    private ListColumnStatement joinList;

    public TableDef(String table) {
        this(table, null);
    }

    public TableDef(String table, String alias) {
        AliasStatement aliasStatement = new AliasStatement();
        aliasStatement.setColumn(new SymbolStatement.SingleMarkStatement(table));
        this.statement = aliasStatement;
        if (alias != null && !alias.isEmpty()) {
            this.as(alias);
        }
    }

    protected TableDef(AliasStatement statement) {
        this(statement, null);
    }

    protected TableDef(AliasStatement statement, ListColumnStatement joinList) {
        this.statement = statement;
        this.joinList = joinList;
    }

    public AliasStatement getStatement() {
        return statement;
    }

    public ListColumnStatement getJoinList() {
        return joinList;
    }

    protected TableDef as(String alias) {
        statement.setAlias(new SymbolStatement.SingleMarkStatement(alias));
        return this;
    }

    public JoinOnDef join(String table) {
        return join(FunctionDef.table(table));
    }

    public JoinOnDef join(TableDef tableDef) {
        return new JoinOnDef(
                this,
                new JoinStatement.InnerJoinStatement(),
                tableDef.getStatement()
        );
    }

    public JoinOnDef leftJoin(String table) {
        return leftJoin(FunctionDef.table(table));
    }

    public JoinOnDef leftJoin(TableDef tableDef) {
        return new JoinOnDef(this, new JoinStatement.LeftJoinStatement(), tableDef.getStatement());
    }

    public JoinOnDef rightJoin(String table) {
        return rightJoin(FunctionDef.table(table));
    }

    public JoinOnDef rightJoin(TableDef tableDef) {
        return new JoinOnDef(this, new JoinStatement.RightJoinStatement(), tableDef.getStatement());
    }

    public JoinOnDef innerJoin(String table) {
        return innerJoin(FunctionDef.table(table));
    }

    public JoinOnDef innerJoin(TableDef tableDef) {
        return new JoinOnDef(this, new JoinStatement.InnerJoinStatement(), tableDef.getStatement());
    }

    public JoinOnDef fullJoin(String table) {
        return fullJoin(FunctionDef.table(table));
    }

    public JoinOnDef fullJoin(TableDef tableDef) {
        return new JoinOnDef(
                this,
                new JoinStatement.FullJoinStatement(),
                tableDef.getStatement()
        );
    }

    public TableDef crossJoin(String table) {
        return crossJoin(FunctionDef.table(table));
    }

    public TableDef crossJoin(TableDef tableDef) {
        JoinStatement.CrossJoinStatement joinStatement =
                new JoinStatement.CrossJoinStatement();
        return join(joinStatement, tableDef.getStatement());
    }

    /**
     * 追加标准 {@code NATURAL [INNER] JOIN}。
     */
    public TableDef naturalJoin(String table) {
        return naturalJoin(FunctionDef.table(table));
    }

    public TableDef naturalJoin(TableDef tableDef) {
        return naturalJoin(
                new JoinStatement.InnerJoinStatement(),
                tableDef
        );
    }

    /**
     * 追加标准 {@code NATURAL LEFT JOIN}。
     */
    public TableDef naturalLeftJoin(String table) {
        return naturalLeftJoin(FunctionDef.table(table));
    }

    public TableDef naturalLeftJoin(TableDef tableDef) {
        return naturalJoin(
                new JoinStatement.LeftJoinStatement(),
                tableDef
        );
    }

    /**
     * 追加标准 {@code NATURAL RIGHT JOIN}。
     */
    public TableDef naturalRightJoin(String table) {
        return naturalRightJoin(FunctionDef.table(table));
    }

    public TableDef naturalRightJoin(TableDef tableDef) {
        return naturalJoin(
                new JoinStatement.RightJoinStatement(),
                tableDef
        );
    }

    /**
     * 追加标准 {@code NATURAL FULL JOIN}。
     */
    public TableDef naturalFullJoin(String table) {
        return naturalFullJoin(FunctionDef.table(table));
    }

    public TableDef naturalFullJoin(TableDef tableDef) {
        return naturalJoin(
                new JoinStatement.FullJoinStatement(),
                tableDef
        );
    }

    private TableDef naturalJoin(
            JoinStatement joinStatement,
            TableDef tableDef
    ) {
        joinStatement.setNatural(true);
        return join(joinStatement, tableDef.getStatement());
    }

    public TableDef leftJoin(String table, String column, String column2) {
        return leftJoin(FunctionDef.table(table), FunctionDef.column(column), FunctionDef.column(column2));
    }

    public TableDef leftJoin(TableDef tableDef, ColumnDef columnDef, ColumnDef columnDef2) {
        return join(new JoinStatement.LeftJoinStatement(), tableDef.getStatement(), columnDef.getStatement(), columnDef2.getStatement());
    }

    public TableDef rightJoin(String table, String column, String column2) {
        return rightJoin(FunctionDef.table(table), FunctionDef.column(column), FunctionDef.column(column2));
    }

    public TableDef rightJoin(TableDef tableDef, ColumnDef columnDef, ColumnDef columnDef2) {
        return join(new JoinStatement.RightJoinStatement(), tableDef.getStatement(), columnDef.getStatement(), columnDef2.getStatement());
    }

    public TableDef innerJoin(String table, String column, String column2) {
        return innerJoin(FunctionDef.table(table), FunctionDef.column(column), FunctionDef.column(column2));
    }

    public TableDef innerJoin(TableDef tableDef, ColumnDef columnDef, ColumnDef columnDef2) {
        return join(new JoinStatement.InnerJoinStatement(), tableDef.getStatement(), columnDef.getStatement(), columnDef2.getStatement());
    }

    public TableDef join(String table, String column, String column2) {
        return join(
                FunctionDef.table(table),
                FunctionDef.column(column),
                FunctionDef.column(column2)
        );
    }

    public TableDef join(
            TableDef tableDef,
            ColumnDef columnDef,
            ColumnDef columnDef2
    ) {
        return join(
                new JoinStatement.InnerJoinStatement(),
                tableDef.getStatement(),
                columnDef.getStatement(),
                columnDef2.getStatement()
        );
    }

    public TableDef fullJoin(String table, String column, String column2) {
        return fullJoin(
                FunctionDef.table(table),
                FunctionDef.column(column),
                FunctionDef.column(column2)
        );
    }

    public TableDef fullJoin(
            TableDef tableDef,
            ColumnDef columnDef,
            ColumnDef columnDef2
    ) {
        return join(
                new JoinStatement.FullJoinStatement(),
                tableDef.getStatement(),
                columnDef.getStatement(),
                columnDef2.getStatement()
        );
    }

    protected TableDef join(JoinStatement joinStatement, Statement joinTable, Statement leftColumn, Statement rightColumn) {
        joinStatement.setJoinTable(joinTable);
        ConditionStatement conditionStatement = new ConditionStatement();
        conditionStatement.setLeft(leftColumn);
        conditionStatement.setOper(new OperStatement.EQStatement());
        conditionStatement.setRight(rightColumn);
        return join(joinStatement, joinTable, conditionStatement);
    }

    protected TableDef join(JoinStatement joinStatement, Statement joinTable, ConditionStatement conditionStatement) {
        if (conditionStatement != null) {
            joinStatement.setOn(conditionStatement);
        }
        return join(joinStatement, joinTable);
    }

    protected TableDef join(
            JoinStatement joinStatement,
            Statement joinTable
    ) {
        joinStatement.setJoinTable(joinTable);
        if (joinList == null) {
            ListColumnStatement joinList = new ListColumnStatement(" ");
            joinList.add(joinStatement);
            return new TableDef(statement, joinList);

        } else {
            joinList.add(joinStatement);
            return this;
        }
    }

    public static class JoinOnDef {
        private TableDef tableDef;
        private JoinStatement joinStatement;
        private Statement joinTable;

        protected JoinOnDef(TableDef tableDef, JoinStatement joinStatement, Statement joinTable) {
            this.tableDef = tableDef;
            this.joinStatement = joinStatement;
            this.joinTable = joinTable;
        }

        public TableDef on(ConditionDef conditionDef) {
            return tableDef.join(joinStatement, joinTable, conditionDef.getStatement());
        }

        /**
         * 使用标准 {@code USING (column...)} 完成连接。
         */
        public TableDef using(String... columns) {
            if (columns == null || columns.length == 0) {
                throw new DreamRunTimeException(
                        "JOIN USING列不能为空"
                );
            }
            ListColumnStatement listColumnStatement =
                    new ListColumnStatement(",");
            for (String column : columns) {
                if (column == null || column.trim().isEmpty()) {
                    throw new DreamRunTimeException(
                            "JOIN USING列名不能为空"
                    );
                }
                listColumnStatement.add(
                        new SymbolStatement.SingleMarkStatement(column)
                );
            }
            joinStatement.setUsing(
                    new BraceStatement(listColumnStatement)
            );
            return tableDef.join(joinStatement, joinTable, null);
        }
    }
}
