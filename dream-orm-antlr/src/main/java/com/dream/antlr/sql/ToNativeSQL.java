package com.dream.antlr.sql;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.*;

import java.util.List;

/**
 * 方言翻译的基础实现。
 * 普通 AST 节点在这里按原始 SQL 结构输出，具体数据库只覆盖存在语法或语义差异的节点。
 */
public class ToNativeSQL extends ToSQL {
    @Override
    public String getName() {
        String name;
        String className = this.getClass().getSimpleName().toLowerCase();
        if (className.length() > 2 && className.startsWith("to")) {
            name = className.substring(2);
        } else {
            name = className;
        }
        return name;
    }

    @Override
    protected String before(Statement statement) {
        return statement.getQuickValue();
    }

    @Override
    protected void after(Statement statement, String sql) {

    }

    @Override
    protected String toString(PackageStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return toStr(statement.getStatement(), assist, invokerList) + (statement.isSemicolon() ? ";" : "");
    }

    @Override
    protected String toString(FunctionStatement.RepeatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "REPEAT(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.InStrStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "INSTR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.LocateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LOCATE(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.DateForMatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATE_FORMAT(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.YearExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "EXTRACT(YEAR FROM " + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.QuarterExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "EXTRACT(QUARTER FROM " + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.MonthExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "EXTRACT(MONTH FROM " + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.WeekExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "EXTRACT(WEEK FROM " + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.DayExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "EXTRACT(DAY FROM " + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.HourExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "EXTRACT(HOUR FROM " + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.MinuteExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "EXTRACT(MINUTE FROM " + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.SecondExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "EXTRACT(SECOND FROM " + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.StrToDateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "STR_TO_DATE(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(UnionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        StringBuilder builder = new StringBuilder();
        if (statement.getLeft() != null) {
            builder.append(toStr(
                            statement.getLeft(),
                            assist,
                            invokerList
                    ))
                    .append(' ');
        }
        builder.append(statement.getOperator())
                .append(statement.isAll() ? " ALL " : " ")
                .append(toStr(
                        statement.getStatement(),
                        assist,
                        invokerList
                ));
        if (statement.getNext() != null) {
            builder.append(' ')
                    .append(toStr(
                            statement.getNext(),
                            assist,
                            invokerList
                    ));
        }
        return builder.toString();
    }

    @Override
    protected String toString(ForUpdateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        StringBuilder builder = new StringBuilder("FOR ")
                .append(statement.isShare() ? "SHARE" : "UPDATE");
        if (statement.getOfList() != null) {
            builder.append(" OF ")
                    .append(toStr(statement.getOfList(), assist, invokerList));
        }
        if (statement.isSkipLocked()) {
            builder.append(" SKIP LOCKED");
        } else if (statement.isNoWait()) {
            builder.append(" NOWAIT");
        }
        return builder.toString();
    }

    @Override
    protected String toString(ForUpdateNoWaitStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "FOR UPDATE NOWAIT";
    }

    @Override
    protected String toString(AliasStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return toStr(statement.getColumn(), assist, invokerList)
                + (statement.isShowAlias() ? " AS " : " ")
                + toStr(statement.getAlias(), assist, invokerList)
                + (statement.getColumns() != null
                ? toStr(statement.getColumns(), assist, invokerList)
                : "");
    }

    @Override
    protected String toString(IntervalStatement.YearIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "INTERVAL " + toStr(statement.getStatement(), assist, invokerList) + " YEAR";
    }

    @Override
    protected String toString(IntervalStatement.QuarterIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "INTERVAL " + toStr(statement.getStatement(), assist, invokerList) + " QUARTER";
    }

    @Override
    protected String toString(IntervalStatement.MonthIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "INTERVAL " + toStr(statement.getStatement(), assist, invokerList) + " MONTH";
    }

    @Override
    protected String toString(IntervalStatement.WeekIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "INTERVAL " + toStr(statement.getStatement(), assist, invokerList) + " WEEK";
    }

    @Override
    protected String toString(IntervalStatement.DayIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "INTERVAL " + toStr(statement.getStatement(), assist, invokerList) + " DAY";
    }

    @Override
    protected String toString(IntervalStatement.HourIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "INTERVAL " + toStr(statement.getStatement(), assist, invokerList) + " HOUR";
    }

    @Override
    protected String toString(IntervalStatement.MinuteIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "INTERVAL " + toStr(statement.getStatement(), assist, invokerList) + " MINUTE";
    }

    @Override
    protected String toString(IntervalStatement.SecondIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "INTERVAL " + toStr(statement.getStatement(), assist, invokerList) + " SECOND";
    }

    @Override
    protected String toString(IntervalStatement.MysqlIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "INTERVAL "
                + toStr(statement.getStatement(), assist, invokerList)
                + " "
                + statement.getUnit();
    }

    @Override
    protected String toString(UpdateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        StringBuilder builder = new StringBuilder("UPDATE ");
        if (statement.getHint() != null) {
            builder.append(toStr(statement.getHint(), assist, invokerList))
                    .append(" ");
        }
        if (statement.isLowPriority()) {
            builder.append("LOW_PRIORITY ");
        }
        if (statement.isIgnore()) {
            builder.append("IGNORE ");
        }
        builder.append(toStr(statement.getTable(), assist, invokerList));
        if (statement.getJoinList() != null) {
            String joins = toStr(statement.getJoinList(), assist, invokerList);
            // 逗号连接本身已带前导逗号，显式 JOIN 关键字才需要补空格。
            if (!joins.startsWith(",")) {
                builder.append(" ");
            }
            builder.append(joins);
        }
        builder.append(" SET ")
                .append(toStr(statement.getConditionList(), assist, invokerList));
        if (statement.getWhere() != null) {
            builder.append(" ").append(toStr(statement.getWhere(), assist, invokerList));
        }
        if (statement.getOrder() != null) {
            builder.append(" ").append(toStr(statement.getOrder(), assist, invokerList));
        }
        if (statement.getLimit() != null) {
            builder.append(" ").append(toStr(statement.getLimit(), assist, invokerList));
        }
        return builder.toString();
    }

    @Override
    protected String toString(InsertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement columns = statement.getColumns();
        StringBuilder builder = new StringBuilder("INSERT ");
        if (statement.getHint() != null) {
            builder.append(toStr(statement.getHint(), assist, invokerList))
                    .append(" ");
        }
        if (statement.getPriority() != null) {
            builder.append(statement.getPriority()).append(" ");
        }
        if (statement.isIgnore()) {
            builder.append("IGNORE ");
        } else if (statement.getPriority() == null) {
            builder.append(" ");
        }
        builder.append("INTO ")
                .append(toStr(statement.getTable(), assist, invokerList));
        if (statement.getSetStatement() != null) {
            builder.append(" SET ")
                    .append(toStr(statement.getSetStatement(), assist, invokerList));
        } else {
            builder.append(columns != null ? toStr(columns, assist, invokerList) : " ")
                    .append(toStr(statement.getValues(), assist, invokerList));
        }
        if (statement.getRowAlias() != null) {
            builder.append(" ")
                    .append(toStr(statement.getRowAlias(), assist, invokerList));
        }
        if (statement.getUpsert() != null) {
            builder.append(" ").append(toStr(statement.getUpsert(), assist, invokerList));
        }
        return builder.toString();
    }

    @Override
    protected String toString(InsertStatement.ValuesStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "VALUES" + toStr(statement.getStatement(), assist, invokerList);
    }

    @Override
    protected String toString(InsertStatement.DuplicateKeyUpdateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "ON DUPLICATE KEY UPDATE "
                + toStr(statement.getConditionList(), assist, invokerList);
    }

    @Override
    protected String toString(InsertStatement.ValuesReferenceStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "VALUES(" + toStr(statement.getColumn(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(InsertStatement.RowAliasStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "AS "
                + toStr(statement.getAlias(), assist, invokerList)
                + (statement.getColumns() != null
                ? toStr(statement.getColumns(), assist, invokerList)
                : "");
    }

    @Override
    protected String toString(DeleteStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        StringBuilder builder = new StringBuilder("DELETE ");
        if (statement.getHint() != null) {
            builder.append(toStr(statement.getHint(), assist, invokerList))
                    .append(" ");
        }
        if (statement.isLowPriority()) {
            builder.append("LOW_PRIORITY ");
        }
        if (statement.isQuick()) {
            builder.append("QUICK ");
        }
        if (statement.isIgnore()) {
            builder.append("IGNORE ");
        }
        if (statement.getTargetList() != null) {
            FromStatement tableReferences =
                    (FromStatement) statement.getTableReferences();
            // MySQL 同时支持 'DELETE targets FROM ...' 和 'DELETE FROM targets USING ...'。
            if (statement.isUsingSyntax()) {
                builder.append("FROM ")
                        .append(toStr(statement.getTargetList(), assist, invokerList))
                        .append(" USING ");
            } else {
                builder.append(toStr(statement.getTargetList(), assist, invokerList))
                        .append(" FROM ");
            }
            builder.append(toStr(tableReferences.getMainTable(), assist, invokerList));
            if (tableReferences.getJoinList() != null) {
                String joins = toStr(
                        tableReferences.getJoinList(),
                        assist,
                        invokerList
                );
                if (!joins.startsWith(",")) {
                    builder.append(" ");
                }
                builder.append(joins);
            }
        } else {
            builder.append("FROM ")
                    .append(toStr(statement.getTable(), assist, invokerList));
        }
        if (statement.getWhere() != null) {
            builder.append(" ").append(toStr(statement.getWhere(), assist, invokerList));
        }
        if (statement.getOrder() != null) {
            builder.append(" ").append(toStr(statement.getOrder(), assist, invokerList));
        }
        if (statement.getLimit() != null) {
            builder.append(" ").append(toStr(statement.getLimit(), assist, invokerList));
        }
        return builder.toString();
    }

    @Override
    protected String toString(ReplaceIntoStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement columns = statement.getColumns();
        return "REPLACE "
                + (statement.getHint() != null
                ? toStr(statement.getHint(), assist, invokerList) + " "
                : "")
                + (statement.getPriority() != null
                ? statement.getPriority() + " "
                : "")
                + "INTO "
                + toStr(statement.getTable(), assist, invokerList)
                + (statement.getSetStatement() != null
                ? " SET " + toStr(
                statement.getSetStatement(),
                assist,
                invokerList
        )
                : (columns != null
                   ? toStr(columns, assist, invokerList)
                   : " ")
                  + toStr(statement.getValues(), assist, invokerList));
    }

    @Override
    protected String toString(LoadDataStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        StringBuilder builder = new StringBuilder("LOAD DATA ");
        if (statement.getPriority() != null) {
            builder.append(statement.getPriority()).append(" ");
        }
        if (statement.isLocal()) {
            builder.append("LOCAL ");
        }
        builder.append("INFILE ")
                .append(toStr(statement.getInfile(), assist, invokerList));
        if (statement.getConflictMode() != null) {
            builder.append(" ").append(statement.getConflictMode());
        }
        builder.append(" INTO TABLE ")
                .append(toStr(statement.getTable(), assist, invokerList));
        if (statement.getCharacterSet() != null) {
            builder.append(" CHARACTER SET ")
                    .append(toStr(
                            statement.getCharacterSet(),
                            assist,
                            invokerList
                    ));
        }
        if (statement.isFieldsSpecified()) {
            builder.append(" FIELDS");
            if (statement.getFieldsTerminatedBy() != null) {
                builder.append(" TERMINATED BY ")
                        .append(toStr(
                                statement.getFieldsTerminatedBy(),
                                assist,
                                invokerList
                        ));
            }
            if (statement.getEnclosedBy() != null) {
                builder.append(
                        statement.isOptionallyEnclosed()
                                ? " OPTIONALLY ENCLOSED BY "
                                : " ENCLOSED BY "
                ).append(toStr(
                        statement.getEnclosedBy(),
                        assist,
                        invokerList
                ));
            }
            if (statement.getEscapedBy() != null) {
                builder.append(" ESCAPED BY ")
                        .append(toStr(
                                statement.getEscapedBy(),
                                assist,
                                invokerList
                        ));
            }
        }
        if (statement.isLinesSpecified()) {
            builder.append(" LINES");
            if (statement.getLinesStartingBy() != null) {
                builder.append(" STARTING BY ")
                        .append(toStr(
                                statement.getLinesStartingBy(),
                                assist,
                                invokerList
                        ));
            }
            if (statement.getLinesTerminatedBy() != null) {
                builder.append(" TERMINATED BY ")
                        .append(toStr(
                                statement.getLinesTerminatedBy(),
                                assist,
                                invokerList
                        ));
            }
        }
        if (statement.getIgnoreLines() != null) {
            builder.append(" IGNORE ")
                    .append(toStr(
                            statement.getIgnoreLines(),
                            assist,
                            invokerList
                    ))
                    .append(" LINES");
        }
        if (statement.getColumns() != null) {
            builder.append(" ")
                    .append(toStr(
                            statement.getColumns(),
                            assist,
                            invokerList
                    ));
        }
        if (statement.getSetStatement() != null) {
            builder.append(" SET ")
                    .append(toStr(
                            statement.getSetStatement(),
                            assist,
                            invokerList
                    ));
        }
        return builder.toString();
    }

    @Override
    protected String toString(LimitStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        StringBuilder builder = new StringBuilder();
        if (statement.isOffset()) {
            builder.append("LIMIT " + toStr(statement.getFirst(), assist, invokerList));
            if (statement.getSecond() != null) {
                builder.append(" OFFSET " + toStr(statement.getSecond(), assist, invokerList));
            }
        } else {
            builder.append("LIMIT " + toStr(statement.getFirst(), assist, invokerList));
            if (statement.getSecond() != null) {
                builder.append("," + toStr(statement.getSecond(), assist, invokerList));
            }
        }
        return builder.toString();
    }

    @Override
    protected String toString(OrderStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "ORDER BY " + toStr(statement.getStatement(), assist, invokerList);
    }

    @Override
    protected String toString(OrderStatement.AscStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return toStr(statement.getSort(), assist, invokerList) + " ASC";
    }

    @Override
    protected String toString(OrderStatement.DescStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return toStr(statement.getSort(), assist, invokerList) + " DESC";
    }

    @Override
    protected String toString(HavingStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "HAVING " + toStr(statement.getCondition(), assist, invokerList);
    }

    @Override
    protected String toString(WindowStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "WINDOW " + toStr(statement.getWindowList(), assist, invokerList);
    }

    @Override
    protected String toString(NamedWindowStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return toStr(statement.getName(), assist, invokerList)
                + " AS ("
                + toStr(
                statement.getSpecification(),
                assist,
                invokerList
        ).trim()
                + ")";
    }

    @Override
    protected String toString(GroupStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "GROUP BY " + toStr(statement.getGroup(), assist, invokerList)
                + (statement.isRollup() ? " WITH ROLLUP" : "");
    }

    @Override
    protected String toString(WhereStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        String condition = toStr(statement.getStatement(), assist, invokerList);
        return "WHERE " + condition;
    }

    @Override
    protected String toString(HintStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return statement.getValue();
    }

    @Override
    protected String toString(OperStatement.LTStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "<";
    }

    @Override
    protected String toString(OperStatement.LEQStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "<=";
    }

    @Override
    protected String toString(OperStatement.GTStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return ">";
    }

    @Override
    protected String toString(OperStatement.GEQStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return ">=";
    }

    @Override
    protected String toString(OperStatement.EQStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "=";
    }

    @Override
    protected String toString(OperStatement.NullSafeEqStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "<=>";
    }

    @Override
    protected String toString(OperStatement.NEQStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "<>";
    }

    @Override
    protected String toString(OperStatement.QuantifiedComparisonStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " " + statement.getComparison()
                + " " + statement.getQuantifier()
                + " ";
    }

    @Override
    protected String toString(OperStatement.LIKEStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " LIKE ";
    }

    @Override
    protected String toString(OperStatement.SoundsLikeStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " SOUNDS LIKE ";
    }

    @Override
    protected String toString(OperStatement.MemberOfStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " MEMBER OF";
    }

    @Override
    protected String toString(OperStatement.RegExpStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " REGEXP ";
    }

    @Override
    protected String toString(OperStatement.ISStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " IS ";
    }

    @Override
    protected String toString(OperStatement.INStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " IN ";
    }

    @Override
    protected String toString(OperStatement.NOTStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " NOT ";
    }

    @Override
    protected String toString(OperStatement.EXISTSStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " EXISTS ";
    }

    @Override
    protected String toString(OperStatement.STARStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "*";
    }

    @Override
    protected String toString(OperStatement.DIVIDEStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "/";
    }

    @Override
    protected String toString(OperStatement.DIVStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " DIV ";
    }

    @Override
    protected String toString(OperStatement.MODStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "%";
    }

    @Override
    protected String toString(OperStatement.JsonExtractOperatorStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "->";
    }

    @Override
    protected String toString(OperStatement.JsonUnquoteOperatorStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "->>";
    }

    @Override
    protected String toString(BraceStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ListColumnStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = statement.getColumnList();
        if (columnList.length == 0) {
            return "";
        }
        String cut = toStr(statement.getCut(), assist, invokerList);
        StringBuilder stringBuilder = new StringBuilder();
        int i;
        for (i = 0; i < columnList.length; i++) {
            String column = toStr(columnList[i], assist, invokerList);
            if (column != null && !column.isEmpty()) {
                stringBuilder.append(column + cut);
            }
        }
        if (stringBuilder.length() > 0) {
            return stringBuilder.substring(0, stringBuilder.length() - cut.length());
        }
        return stringBuilder.toString();
    }

    @Override
    protected String toString(SymbolStatement statement, Assist assist, List<Invoker> invokerList) {
        return statement.getSymbol();
    }

    @Override
    protected String toString(SymbolStatement.SingleMarkStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return statement.getSymbol();
    }

    @Override
    protected String toString(BinaryStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "BINARY " + toStr(statement.getStatement(), assist, invokerList);
    }

    @Override
    protected String toString(CollateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return toStr(statement.getStatement(), assist, invokerList)
                + " COLLATE "
                + toStr(statement.getCollation(), assist, invokerList);
    }

    @Override
    protected String toString(LiteralStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return statement.getValue();
    }

    @Override
    protected String toString(UserVariableStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "@" + statement.getName();
    }

    @Override
    protected String toString(SelectIntoStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        StringBuilder builder = new StringBuilder("INTO ");
        // 用户变量没有文件导出选项；OUTFILE/DUMPFILE 才继续输出字符集和格式子句。
        if (statement.getMode() == SelectIntoStatement.Mode.VARIABLES) {
            builder.append(toStr(
                    statement.getTargets(),
                    assist,
                    invokerList
            ));
            return builder.toString();
        }
        builder.append(statement.getMode().name())
                .append(" ")
                .append(toStr(statement.getTargets(), assist, invokerList));
        if (statement.getCharacterSet() != null) {
            builder.append(" CHARACTER SET ")
                    .append(statement.getCharacterSet());
        }
        if (statement.getFieldsTerminated() != null
                || statement.getFieldsOptionallyEnclosed() != null
                || statement.getFieldsEscaped() != null) {
            builder.append(" FIELDS");
            if (statement.getFieldsTerminated() != null) {
                builder.append(" TERMINATED BY ")
                        .append(toStr(
                                statement.getFieldsTerminated(),
                                assist,
                                invokerList
                        ));
            }
            if (statement.getFieldsOptionallyEnclosed() != null) {
                builder.append(statement.isOptionallyKeyword()
                                ? " OPTIONALLY ENCLOSED BY "
                                : " ENCLOSED BY ")
                        .append(toStr(
                                statement.getFieldsOptionallyEnclosed(),
                                assist,
                                invokerList
                        ));
            }
            if (statement.getFieldsEscaped() != null) {
                builder.append(" ESCAPED BY ")
                        .append(toStr(
                                statement.getFieldsEscaped(),
                                assist,
                                invokerList
                        ));
            }
        }
        if (statement.getLinesStarting() != null
                || statement.getLinesTerminated() != null) {
            builder.append(" LINES");
            if (statement.getLinesStarting() != null) {
                builder.append(" STARTING BY ")
                        .append(toStr(
                                statement.getLinesStarting(),
                                assist,
                                invokerList
                        ));
            }
            if (statement.getLinesTerminated() != null) {
                builder.append(" TERMINATED BY ")
                        .append(toStr(
                                statement.getLinesTerminated(),
                                assist,
                                invokerList
                        ));
            }
        }
        return builder.toString();
    }

    @Override
    protected String toString(QueryStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        StringBuilder builder = new StringBuilder();
        appendQueryPart(builder, toStr(statement.getSelectStatement(), assist, invokerList));
        appendQueryPart(builder, toStr(statement.getSelectIntoStatement(), assist, invokerList));
        appendQueryPart(builder, toStr(statement.getFromStatement(), assist, invokerList));
        appendQueryPart(builder, toStr(statement.getWhereStatement(), assist, invokerList));
        appendQueryPart(builder, toStr(statement.getGroupStatement(), assist, invokerList));
        appendQueryPart(builder, toStr(statement.getHavingStatement(), assist, invokerList));
        appendQueryPart(builder, toStr(statement.getWindowStatement(), assist, invokerList));
        appendQueryPart(builder, toStr(statement.getOrderStatement(), assist, invokerList));
        appendQueryPart(builder, toStr(statement.getLimitStatement(), assist, invokerList));
        appendQueryPart(builder, toStr(statement.getUnionStatement(), assist, invokerList));
        appendQueryPart(builder, toStr(statement.getForUpdateStatement(), assist, invokerList));
        return builder.toString();
    }

    private void appendQueryPart(StringBuilder builder, String part) {
        if (part != null && !part.isEmpty()) {
            if (builder.length() > 0) {
                builder.append(" ");
            }
            builder.append(part);
        }
    }

    @Override
    protected String toString(WithStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "WITH "
                + (statement.isRecursive() ? "RECURSIVE " : "")
                + toStr(statement.getAliasStatement(), assist, invokerList)
                + toStr(statement.getStatement(), assist, invokerList);
    }

    @Override
    protected String toString(WithStatement.WithAliasStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return toStr(statement.getAliasStatement(), assist, invokerList)
                + (statement.getColumns() != null
                ? toStr(statement.getColumns(), assist, invokerList)
                : "")
                + " AS "
                + toStr(statement.getStatement(), assist, invokerList);
    }

    @Override
    protected String toString(SelectStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        StringBuilder builder = new StringBuilder("SELECT ");
        if (statement.getHint() != null) {
            builder.append(toStr(statement.getHint(), assist, invokerList))
                    .append(" ");
        }
        if (statement.isDistinct()) {
            builder.append("DISTINCT ");
        }
        for (String modifier : statement.getModifiers()) {
            builder.append(modifier).append(" ");
        }
        return builder.append(
                toStr(statement.getSelectList(), assist, invokerList)
        ).toString();
    }

    @Override
    protected String toString(FunctionStatement.AsciiStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "ASCII(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.CharLengthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CHAR_LENGTH(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.LengthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LENGTH(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ConcatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONCAT(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.GroupConcatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        boolean distinct = statement.isDistinct();
        boolean all = statement.isAll();
        Statement order = statement.getOrder();
        Statement separator = statement.getSeparator();
        StringBuilder builder = new StringBuilder();
        if (distinct) {
            builder.append("DISTINCT ");
        }
        if (all) {
            builder.append("ALL ");
        }
        builder.append(toStr(statement.getParamsStatement(), assist, invokerList));
        if (order != null) {
            builder.append(" " + toStr(order, assist, invokerList));
        }
        if (separator != null) {
            builder.append(" SEPARATOR " + toStr(separator, assist, invokerList));
        }
        return "GROUP_CONCAT(" + builder + ")";
    }

    @Override
    protected String toString(FunctionStatement.ConcatWsStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONCAT_WS(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.StrcmpStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "STRCMP(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.FindInSetStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "FIND_IN_SET(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.LcaseStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LCASE(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.LowerStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LOWER(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConditionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        String sql = toStr(statement.getLeft(), assist, invokerList)
                + toStr(statement.getOper(), assist, invokerList)
                + toStr(statement.getRight(), assist, invokerList);
        if (statement.getOper() instanceof OperStatement.LIKEStatement) {
            OperStatement.LIKEStatement likeStatement =
                    (OperStatement.LIKEStatement) statement.getOper();
            if (likeStatement.getEscape() != null) {
                sql += " ESCAPE "
                        + toStr(likeStatement.getEscape(), assist, invokerList);
            }
        }
        return sql;
    }

    @Override
    protected String toString(FunctionStatement.LeftStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LEFT(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.RightStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "RIGHT(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.LtrimStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LTRIM(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ReverseStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "REVERSE(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ReplaceStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "REPLACE(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.RtrimStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "RTRIM(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.SubStrStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "SUBSTR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.TrimStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (statement.isSpecialSyntax()) {
            StringBuilder builder = new StringBuilder("TRIM(")
                    .append(statement.getMode() == null
                            ? "BOTH"
                            : statement.getMode());
            if (statement.getRemoval() != null) {
                builder.append(' ')
                        .append(toStr(
                                statement.getRemoval(),
                                assist,
                                invokerList
                        ));
            }
            return builder.append(" FROM ")
                    .append(toStr(
                            statement.getSource(),
                            assist,
                            invokerList
                    ))
                    .append(')')
                    .toString();
        }
        return "TRIM(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.SpaceStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "SPACE(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.UcaseStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "UCASE(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.UpperStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "UPPER(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.LpadStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LPAD(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.RpadStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "RPAD(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.AbsStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "ABS(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.AvgStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "AVG(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.AcosStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "ACOS(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.AsinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "ASIN(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.SinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "SIN(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.AtanStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "ATAN(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.Atan2Statement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "ATAN2(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.CeilStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CEIL(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.CeilingStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CEILING(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.CosStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "COS(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.CotStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "COT(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.CountStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "COUNT(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ExpStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "EXP(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.FloorStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "FLOOR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.LnStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LN(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.LogStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LOG(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.Log2Statement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LOG2(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.Log10Statement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LOG10(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.MaxStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "MAX(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.MinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "MIN(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ModStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "MOD(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.PiStatement statement, Assist assist, List<Invoker> invokerList) {
        return "PI()";
    }

    @Override
    protected String toString(FunctionStatement.PowStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "POW(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.PowerStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "POWER(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.RandStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return columnList.length == 0
                ? "RAND()"
                : "RAND(" + toStr(columnList[0], assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.RoundStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "ROUND(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.SignStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "SIGN(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.SqrtStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "SQRT(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.SumStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "SUM(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.TanStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TAN(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.TruncateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TRUNCATE(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.DateAddStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATE_ADD(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.DateSubStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATE_SUB(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.CurDateStatement statement, Assist assist, List<Invoker> invokerList) {
        return "CURDATE()";
    }

    @Override
    protected String toString(FunctionStatement.CurrentDateStatement statement, Assist assist, List<Invoker> invokerList) {
        return "CURRENT_DATE()";
    }

    @Override
    protected String toString(FunctionStatement.CurTimeStatement statement, Assist assist, List<Invoker> invokerList) {
        return "CURTIME()";
    }

    @Override
    protected String toString(FunctionStatement.CurrentTimeStatement statement, Assist assist, List<Invoker> invokerList) {
        return "CURRENT_TIME()";
    }

    @Override
    protected String toString(FunctionStatement.DateDiffStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATEDIFF(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.DayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DAY(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.DayOfWeekStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DAYOFWEEK(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.DayOfYearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DAYOFYEAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.HourStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "HOUR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.MinuteStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "MINUTE(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.LastDayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LAST_DAY(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.MonthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "MONTH(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.UnixTimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "UNIX_TIMESTAMP(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.FromUnixTimeStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "FROM_UNIXTIME(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.DateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATE(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.TimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TIMESTAMP(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.NowStatement statement, Assist assist, List<Invoker> invokerList) {
        return "NOW()";
    }

    @Override
    protected String toString(FunctionStatement.SysDateStatement statement, Assist assist, List<Invoker> invokerList) {
        return "SYSDATE()";
    }

    @Override
    protected String toString(FunctionStatement.QuarterStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "QUARTER(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.SecondStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "SECOND(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.WeekDayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "WEEKDAY(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.WeekOfYearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "WEEKOFYEAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.YearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "YEAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.IsNullStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "ISNULL(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.IfNullStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "IFNULL(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.CoalesceStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "COALESCE(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.NullIfStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "NULLIF(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.IfStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "IF(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ToCharStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ToNumberStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ToDateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_DATE(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ToTimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_TIMESTAMP(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.JsonExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "JSON_EXTRACT(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.JsonUnquoteStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "JSON_UNQUOTE(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.JsonObjectStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "JSON_OBJECT(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.JsonArrayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "JSON_ARRAY(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.JsonArrayAggStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "JSON_ARRAYAGG(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(MatchStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "MATCH"
                + toStr(statement.getColumns(), assist, invokerList)
                + " AGAINST("
                + toStr(statement.getAgainst(), assist, invokerList)
                + (statement.getModifier() == null
                ? ""
                : " " + statement.getModifier())
                + ")";
    }

    @Override
    protected String toString(JsonTableStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "JSON_TABLE("
                + toStr(statement.getSource(), assist, invokerList)
                + ","
                + toStr(statement.getPath(), assist, invokerList)
                + " COLUMNS("
                + jsonTableColumns(statement.getColumns(), assist, invokerList)
                + "))";
    }

    @Override
    protected String toString(JsonValueStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        StringBuilder builder = new StringBuilder("JSON_VALUE(");
        builder.append(toStr(statement.getSource(), assist, invokerList))
                .append(",")
                .append(toStr(statement.getPath(), assist, invokerList));
        if (statement.getReturnType() != null) {
            builder.append(" RETURNING ").append(statement.getReturnType());
            if (statement.getReturnTypeParams() != null) {
                builder.append(toStr(
                        statement.getReturnTypeParams(),
                        assist,
                        invokerList
                ));
            }
            if (statement.getReturnTypeSuffix() != null) {
                builder.append(" ")
                        .append(statement.getReturnTypeSuffix());
            }
        }
        if (statement.getOnEmpty() != null) {
            builder.append(" ").append(jsonTableOnClause(
                    statement.getOnEmpty(),
                    assist,
                    invokerList
            ));
        }
        if (statement.getOnError() != null) {
            builder.append(" ").append(jsonTableOnClause(
                    statement.getOnError(),
                    assist,
                    invokerList
            ));
        }
        return builder.append(")").toString();
    }

    private String jsonTableColumns(
            Statement columns,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        ListColumnStatement list = (ListColumnStatement) columns;
        StringBuilder builder = new StringBuilder();
        Statement[] columnList = list.getColumnList();
        for (int i = 0; i < columnList.length; i++) {
            if (i > 0) {
                builder.append(",");
            }
            builder.append(jsonTableColumn(
                    (JsonTableStatement.ColumnStatement) columnList[i],
                    assist,
                    invokerList
            ));
        }
        return builder.toString();
    }

    private String jsonTableColumn(
            JsonTableStatement.ColumnStatement column,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (column.isNested()) {
            return "NESTED PATH "
                    + toStr(column.getPath(), assist, invokerList)
                    + " COLUMNS("
                    + jsonTableColumns(
                    column.getColumns(),
                    assist,
                    invokerList
            )
                    + ")";
        }
        StringBuilder builder = new StringBuilder();
        builder.append(toStr(column.getName(), assist, invokerList))
                .append(" ")
                .append(column.getTypeName());
        if (column.getTypeParams() != null) {
            builder.append(toStr(
                    column.getTypeParams(),
                    assist,
                    invokerList
            ));
        }
        if (column.getTypeSuffix() != null) {
            builder.append(" ").append(column.getTypeSuffix());
        }
        if (column.getCharacterSet() != null) {
            builder.append(" CHARACTER SET ")
                    .append(toStr(
                            column.getCharacterSet(),
                            assist,
                            invokerList
                    ));
        }
        if (column.getCollation() != null) {
            builder.append(" COLLATE ")
                    .append(toStr(
                            column.getCollation(),
                            assist,
                            invokerList
                    ));
        }
        if (column.isExists()) {
            builder.append(" EXISTS");
        }
        if (column.getPath() != null) {
            builder.append(" PATH ")
                    .append(toStr(column.getPath(), assist, invokerList));
        }
        if (column.getOnEmpty() != null) {
            builder.append(" ").append(jsonTableOnClause(
                    column.getOnEmpty(),
                    assist,
                    invokerList
            ));
        }
        if (column.getOnError() != null) {
            builder.append(" ").append(jsonTableOnClause(
                    column.getOnError(),
                    assist,
                    invokerList
            ));
        }
        return builder.toString();
    }

    private String jsonTableOnClause(
            JsonTableStatement.OnClauseStatement clause,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        String content;
        switch (clause.getMode()) {
            case NULL:
                content = "NULL";
                break;
            case ERROR:
                content = "ERROR";
                break;
            case DEFAULT:
                content = "DEFAULT "
                        + toStr(clause.getValue(), assist, invokerList);
                break;
            default:
                throw new AntlrException(
                        "未知JSON_TABLE ON子句模式：" + clause.getMode()
                );
        }
        return content + " ON " + clause.getEvent().name();
    }

    @Override
    protected String toString(FunctionStatement.CastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return toStr(statement.getParamsStatement(), assist, invokerList);
    }

    @Override
    protected String toString(CastTypeStatement.SignedCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS SIGNED)";
    }

    @Override
    protected String toString(CastTypeStatement.UnSignedCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS UNSIGNED)";
    }

    @Override
    protected String toString(CastTypeStatement.FloatCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS FLOAT)";
    }

    @Override
    protected String toString(CastTypeStatement.DoubleCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS DOUBLE)";
    }

    @Override
    protected String toString(CastTypeStatement.CharCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS CHAR)";
    }

    @Override
    protected String toString(CastTypeStatement.DateCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS DATE)";
    }

    @Override
    protected String toString(CastTypeStatement.TimeCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS TIME)";
    }

    @Override
    protected String toString(CastTypeStatement.DateTimeCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS DATETIME)";
    }

    @Override
    protected String toString(CastTypeStatement.DecimalCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS DECIMAL" + toStr(statement.getParamStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(CastTypeStatement.JsonCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS JSON)";
    }

    @Override
    protected String toString(FunctionStatement.ConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return toStr(statement.getParamsStatement(), assist, invokerList);
    }

    @Override
    protected String toString(ConvertTypeStatement.SignedConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT(" + toStr(statement.getStatement(), assist, invokerList) + ",SIGNED)";
    }

    @Override
    protected String toString(ConvertTypeStatement.UnSignedConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT(" + toStr(statement.getStatement(), assist, invokerList) + ",UNSIGNED)";
    }

    @Override
    protected String toString(ConvertTypeStatement.FloatConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT(" + toStr(statement.getStatement(), assist, invokerList) + ",FLOAT)";
    }

    @Override
    protected String toString(ConvertTypeStatement.DoubleConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT(" + toStr(statement.getStatement(), assist, invokerList) + ",DOUBLE)";
    }

    @Override
    protected String toString(ConvertTypeStatement.CharConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT(" + toStr(statement.getStatement(), assist, invokerList) + ",CHAR)";
    }

    @Override
    protected String toString(ConvertTypeStatement.DateConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT(" + toStr(statement.getStatement(), assist, invokerList) + ",DATE)";
    }

    @Override
    protected String toString(ConvertTypeStatement.TimeConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT(" + toStr(statement.getStatement(), assist, invokerList) + ",TIME)";
    }

    @Override
    protected String toString(ConvertTypeStatement.DateTimeConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT(" + toStr(statement.getStatement(), assist, invokerList) + ",DATETIME)";
    }

    @Override
    protected String toString(ConvertTypeStatement.DecimalConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT(" + toStr(statement.getStatement(), assist, invokerList) + ",DECIMAL" + toStr(statement.getParamStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.UsingConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT("
                + toStr(statement.getStatement(), assist, invokerList)
                + " USING "
                + statement.getCharacterSet()
                + ")";
    }

    @Override
    protected String toString(OperStatement.ADDStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "+";
    }

    @Override
    protected String toString(OperStatement.LLMStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "<<";
    }

    @Override
    protected String toString(OperStatement.RRMStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return ">>";
    }

    @Override
    protected String toString(OperStatement.SUBStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "-";
    }

    @Override
    protected String toString(CaseStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CASE " + toStr(statement.getCaseColumn(), assist, invokerList) + " " + toStr(statement.getWhenThenList(), assist, invokerList) + " " + (statement.getElseColumn() != null ? "ELSE " + toStr(statement.getElseColumn(), assist, invokerList) : "") + " END";
    }

    @Override
    protected String toString(CaseStatement.WhenThenStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "WHEN " + toStr(statement.getWhen(), assist, invokerList) + " THEN " + toStr(statement.getThen(), assist, invokerList);
    }

    @Override
    protected String toString(OperStatement.BETWEENStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " BETWEEN ";
    }

    @Override
    protected String toString(OperStatement.ANDStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " AND ";
    }

    @Override
    protected String toString(OperStatement.BITANDStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "&";
    }

    @Override
    protected String toString(OperStatement.BITORStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "|";
    }

    @Override
    protected String toString(OperStatement.BITXORStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "^";
    }

    @Override
    protected String toString(OperStatement.ORStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " OR ";
    }

    @Override
    protected String toString(OperStatement.XORStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " XOR ";
    }

    @Override
    protected String toString(FromStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        String table = toStr(statement.getMainTable(), assist, invokerList);
        String joins = toStr(statement.getJoinList(), assist, invokerList);
        if ("".equals(joins)) {
            return "FROM " + table;
        }
        return "FROM "
                + table
                + (joins.startsWith(",") ? "" : " ")
                + joins;
    }

    @Override
    protected String toString(LateralStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LATERAL " + toStr(statement.getStatement(), assist, invokerList);
    }

    @Override
    protected String toString(TablePartitionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return toStr(statement.getTable(), assist, invokerList)
                + " PARTITION "
                + toStr(statement.getPartitions(), assist, invokerList);
    }

    @Override
    protected String toString(ValuesTableStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "VALUES " + toStr(statement.getRows(), assist, invokerList);
    }

    @Override
    protected String toString(ValuesRowStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "ROW" + toStr(statement.getValues(), assist, invokerList);
    }

    @Override
    protected String toString(JoinStatement.LeftJoinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return joinType(statement, "LEFT JOIN")
                + " "
                + toStr(statement.getJoinTable(), assist, invokerList)
                + joinCondition(statement, assist, invokerList);
    }

    @Override
    protected String toString(JoinStatement.RightJoinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return joinType(statement, "RIGHT JOIN")
                + " "
                + toStr(statement.getJoinTable(), assist, invokerList)
                + joinCondition(statement, assist, invokerList);
    }

    @Override
    protected String toString(JoinStatement.InnerJoinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        String joinType;
        if (statement.isStraightJoin()) {
            joinType = "STRAIGHT_JOIN";
        } else if (statement.isNatural()) {
            joinType = "NATURAL JOIN";
        } else {
            joinType = "INNER JOIN";
        }
        return joinType
                + " "
                + toStr(statement.getJoinTable(), assist, invokerList)
                + joinCondition(statement, assist, invokerList);
    }

    @Override
    protected String toString(JoinStatement.CrossJoinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return joinType(statement, "CROSS JOIN")
                + " "
                + toStr(statement.getJoinTable(), assist, invokerList)
                + joinCondition(statement, assist, invokerList);
    }

    @Override
    protected String toString(JoinStatement.FullJoinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return joinType(statement, "FULL JOIN")
                + " "
                + toStr(statement.getJoinTable(), assist, invokerList)
                + joinCondition(statement, assist, invokerList);
    }

    protected String joinType(JoinStatement statement, String joinType) {
        return statement.isNatural() ? "NATURAL " + joinType : joinType;
    }

    protected String joinCondition(
            JoinStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (statement.getUsing() != null) {
            return " USING " + toStr(statement.getUsing(), assist, invokerList);
        }
        if (statement.getOn() != null) {
            return " ON " + toStr(statement.getOn(), assist, invokerList);
        }
        return "";
    }

    @Override
    protected String toString(JoinStatement.CommaJoinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "," + toStr(statement.getJoinTable(), assist, invokerList);
    }

    @Override
    protected String toString(FuncOverStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return toStr(statement.getFunctionStatement(), assist, invokerList) + " " + toStr(statement.getOverStatement(), assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.RowNumberStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "ROW_NUMBER(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(OverStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (statement.getWindowName() != null) {
            return "OVER " + toStr(statement.getWindowName(), assist, invokerList);
        }
        return "OVER("
                + toStr(statement.getSpecification(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(
            WindowSpecificationStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (statement == null) {
            return "";
        }
        if (statement.getBaseWindowName() != null) {
            // 引用基础命名窗口时，只追加覆盖它的 PARTITION、ORDER 和 frame 子句。
            StringBuilder builder = new StringBuilder(
                    toStr(statement.getBaseWindowName(), assist, invokerList)
            );
            if (statement.getPartitionStatement() != null) {
                builder.append(" ").append(toStr(
                        statement.getPartitionStatement(),
                        assist,
                        invokerList
                ));
            }
            if (statement.getOrderStatement() != null) {
                builder.append(" ").append(toStr(
                        statement.getOrderStatement(),
                        assist,
                        invokerList
                ));
            }
            if (statement.getFrameStatement() != null) {
                builder.append(" ").append(toStr(
                        statement.getFrameStatement(),
                        assist,
                        invokerList
                ));
            }
            return builder.toString();
        }
        StringBuilder builder = new StringBuilder();
        builder.append(toStr(statement.getPartitionStatement(), assist, invokerList))
                .append(" ")
                .append(toStr(statement.getOrderStatement(), assist, invokerList));
        if (statement.getFrameStatement() != null) {
            builder.append(" ")
                    .append(toStr(statement.getFrameStatement(), assist, invokerList));
        }
        return builder.toString();
    }

    @Override
    protected String toString(WindowSpecificationStatement.PartitionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "PARTITION BY " + toStr(statement.getStatement(), assist, invokerList);
    }

    @Override
    protected String toString(WindowFrameStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        StringBuilder builder = new StringBuilder(statement.getUnit().name()).append(" ");
        if (statement.isBetween()) {
            builder.append("BETWEEN ")
                    .append(toStr(statement.getStart(), assist, invokerList))
                    .append(" AND ")
                    .append(toStr(statement.getEnd(), assist, invokerList));
        } else {
            builder.append(toStr(statement.getStart(), assist, invokerList));
        }
        return builder.toString();
    }

    @Override
    protected String toString(WindowBoundStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        switch (statement.getType()) {
            case UNBOUNDED_PRECEDING:
                return "UNBOUNDED PRECEDING";
            case PRECEDING:
                return toStr(statement.getOffset(), assist, invokerList) + " PRECEDING";
            case CURRENT_ROW:
                return "CURRENT ROW";
            case FOLLOWING:
                return toStr(statement.getOffset(), assist, invokerList) + " FOLLOWING";
            case UNBOUNDED_FOLLOWING:
                return "UNBOUNDED FOLLOWING";
            default:
                throw new AntlrException("未知窗口frame边界：" + statement.getType());
        }
    }

    @Override
    protected String toString(InvokerStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "@" + statement.getFunction() + "(" + toStr(statement.getParamStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(MyFunctionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return statement.getFunctionName() + "(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    public String toString(FunctionStatement.ReturnParameterStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return toStr(statement.getParamsStatement(), assist, invokerList);
    }

    @Override
    protected String toString(
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        switch (statement.getKind()) {
            case CREATE_DATABASE:
                return renderCreateDatabase(statement, assist, invokerList);
            case DROP_DATABASE:
                return renderDropDatabase(statement, assist, invokerList);
            case CREATE_TABLE:
                return renderCreateTable(statement, assist, invokerList);
            case ALTER_TABLE:
                return renderAlterTable(statement, assist, invokerList);
            case DROP_TABLE:
                return renderDropTable(statement, assist, invokerList);
            case TRUNCATE_TABLE:
                return renderTruncateTable(statement, assist, invokerList);
            case CREATE_INDEX:
                return renderCreateIndex(statement, assist, invokerList);
            case DROP_INDEX:
                return renderDropIndex(statement, assist, invokerList);
            case RENAME_TABLE:
                return renderRenameTable(statement, assist, invokerList);
            case CREATE_VIEW:
                return renderCreateView(statement, assist, invokerList);
            case ALTER_VIEW:
                return renderAlterView(statement, assist, invokerList);
            case DROP_VIEW:
                return renderDropView(statement, assist, invokerList);
            case ALTER_DATABASE:
                return renderAlterDatabase(statement, assist, invokerList);
            default:
                throw new AntlrException("不支持的DDL语句：" + statement.getKind());
        }
    }

    protected String renderCreateDatabase(
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (!ddlSupportsDatabaseDdl()) {
            throw ddlUnsupported("CREATE DATABASE");
        }
        StringBuilder builder = new StringBuilder("CREATE DATABASE ");
        if (statement.isIfNotExists()) {
            if (!ddlSupportsCreateDatabaseIfNotExists()) {
                throw ddlUnsupported("CREATE DATABASE IF NOT EXISTS");
            }
            builder.append("IF NOT EXISTS ");
        }
        builder.append(toStr(statement.getName(), assist, invokerList));
        appendTableOptions(builder, statement, assist, invokerList);
        return builder.toString();
    }

    protected String renderDropDatabase(
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (!ddlSupportsDatabaseDdl()) {
            throw ddlUnsupported("DROP DATABASE");
        }
        StringBuilder builder = new StringBuilder("DROP DATABASE ");
        if (statement.isIfExists()) {
            if (!ddlSupportsIfExists()) {
                throw ddlUnsupported("DROP DATABASE IF EXISTS");
            }
            builder.append("IF EXISTS ");
        }
        builder.append(toStr(statement.getName(), assist, invokerList));
        return builder.toString();
    }

    protected String renderCreateTable(
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (!ddlSupportsCreateTable()) {
            throw ddlUnsupported("CREATE TABLE");
        }
        StringBuilder builder = new StringBuilder("CREATE ");
        if (statement.isTemporary()) {
            if (!ddlSupportsTemporaryCreateTable()) {
                throw ddlUnsupported("CREATE TEMPORARY TABLE");
            }
            builder.append("TEMPORARY ");
        }
        builder.append("TABLE ");
        if (statement.isIfNotExists()) {
            if (!ddlSupportsIfNotExists()) {
                throw ddlUnsupported("CREATE TABLE IF NOT EXISTS");
            }
            builder.append("IF NOT EXISTS ");
        }
        builder.append(toStr(statement.getName(), assist, invokerList));
        if (statement.getSourceTable() != null) {
            if (!ddlSupportsCreateTableLike()) {
                throw ddlUnsupported("CREATE TABLE LIKE");
            }
            builder.append(
                    ddlCreateTableLikeSuffix(
                            statement.getSourceTable(),
                            assist,
                            invokerList
                    )
            );
            return builder.toString();
        }
        if (statement.getQuery() != null) {
            if (!ddlSupportsCreateTableAsSelect()) {
                throw ddlUnsupported("CREATE TABLE AS SELECT");
            }
            if (!statement.getColumns().isEmpty()) {
                if (!ddlSupportsCreateTableColumnsWithQuery()) {
                    throw ddlUnsupported("CREATE TABLE AS SELECT列定义");
                }
                builder.append('(');
                appendCreateTableColumns(builder, statement, assist, invokerList);
                builder.append(')');
            }
            appendTableOptions(builder, statement, assist, invokerList);
            appendPartitioning(builder, statement, assist, invokerList);
            builder.append(" AS ")
                    .append(toStr(statement.getQuery(), assist, invokerList));
            return builder.toString();
        }
        builder.append('(');
        appendCreateTableColumns(builder, statement, assist, invokerList);
        builder.append(')');
        appendTableOptions(builder, statement, assist, invokerList);
        appendPartitioning(builder, statement, assist, invokerList);
        return builder.toString();
    }

    protected void appendCreateTableColumns(
            StringBuilder builder,
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        boolean first = true;
        for (DdlStatement.ColumnDefinition column : statement.getColumns()) {
            if (!first) {
                builder.append(',');
            }
            first = false;
            builder.append(renderColumn(
                    statement,
                    column,
                    assist,
                    invokerList
            ));
        }
        for (DdlStatement.TableConstraint constraint : statement.getConstraints()) {
            if (ddlSkipConstraint(statement, constraint)) {
                continue;
            }
            if (!first) {
                builder.append(',');
            }
            first = false;
            builder.append(renderConstraint(constraint, assist, invokerList));
        }
    }

    protected void appendPartitioning(
            StringBuilder builder,
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        DdlStatement.Partitioning partitioning =
                statement.getPartitioning();
        if (partitioning == null) {
            return;
        }
        if (!ddlSupportsPartitioning()) {
            throw ddlUnsupported("CREATE TABLE分区定义");
        }
        builder.append(" PARTITION BY ").append(partitioning.getType());
        if (partitioning.getExpression() == null) {
            builder.append("()");
        } else {
            builder.append(' ')
                    .append(toStr(
                            partitioning.getExpression(),
                            assist,
                            invokerList
                    ));
        }
        if (partitioning.getPartitions() != null) {
            builder.append(" PARTITIONS ")
                    .append(partitioning.getPartitions());
        }
        if (partitioning.getDefinitions().isEmpty()) {
            return;
        }
        builder.append(' ')
                .append(renderPartitionDefinitions(
                        partitioning.getDefinitions(),
                        assist,
                        invokerList
                ));
    }

    protected String renderPartitionDefinitions(
            List<DdlStatement.PartitionDefinition> definitions,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        StringBuilder builder = new StringBuilder("(");
        for (int i = 0; i < definitions.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            DdlStatement.PartitionDefinition definition =
                    definitions.get(i);
            builder.append("PARTITION ")
                    .append(toStr(
                            definition.getName(),
                            assist,
                            invokerList
                    ))
                    .append(" VALUES ");
            if ("LESS_THAN".equals(definition.getClauseType())) {
                builder.append("LESS THAN ");
                if (definition.isMaxValue()) {
                    builder.append("MAXVALUE");
                } else {
                    appendPartitionValues(
                            builder,
                            definition.getValues(),
                            assist,
                            invokerList
                    );
                }
            } else {
                builder.append("IN ");
                appendPartitionValues(
                        builder,
                        definition.getValues(),
                        assist,
                        invokerList
                );
            }
        }
        return builder.append(')').toString();
    }

    protected void appendPartitionValues(
            StringBuilder builder,
            List<Statement> values,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        builder.append('(');
        for (int i = 0; i < values.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(toStr(values.get(i), assist, invokerList));
        }
        builder.append(')');
    }

    protected String renderColumn(
            DdlStatement statement,
            DdlStatement.ColumnDefinition column,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return renderColumn(column, assist, invokerList);
    }

    protected boolean ddlSkipConstraint(
            DdlStatement statement,
            DdlStatement.TableConstraint constraint
    ) {
        return false;
    }

    protected String renderColumn(
            DdlStatement.ColumnDefinition column,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        StringBuilder builder = new StringBuilder();
        builder.append(toStr(column.getName(), assist, invokerList))
                .append(' ')
                .append(renderDdlType(column.getTypeDefinition()));
        boolean autoIncrementBeforeModifiers = ddlAutoIncrementBeforeModifiers()
                && hasColumnModifier(
                column,
                DdlStatement.ColumnModifier.Type.AUTO_INCREMENT
        );
        if (autoIncrementBeforeModifiers) {
            builder.append(ddlAutoIncrementClause());
        }
        for (DdlStatement.ColumnModifier modifier : column.getModifiers()) {
            if (autoIncrementBeforeModifiers
                    && modifier.getType()
                    == DdlStatement.ColumnModifier.Type.AUTO_INCREMENT) {
                continue;
            }
            builder.append(renderDdlColumnModifier(
                    modifier,
                    column,
                    assist,
                    invokerList
            ));
        }
        return builder.toString();
    }

    protected String renderDdlType(String typeDefinition) throws AntlrException {
        int leftBrace = typeDefinition.indexOf('(');
        String typeName;
        String suffix;
        if (leftBrace >= 0) {
            typeName = typeDefinition.substring(0, leftBrace).trim();
            suffix = typeDefinition.substring(leftBrace);
        } else {
            typeName = typeDefinition.trim();
            suffix = "";
        }
        return ddlTypeName(typeName) + ddlTypeSuffix(typeName, suffix);
    }

    protected String renderDdlType(DdlStatement.TypeDefinition typeDefinition)
            throws AntlrException {
        String typeName = typeDefinition.getName();
        return ddlTypeName(typeName)
                + ddlTypeSuffix(typeName, typeDefinition.getArguments());
    }

    protected String renderDdlColumnModifier(
            DdlStatement.ColumnModifier modifier,
            DdlStatement.ColumnDefinition column,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        switch (modifier.getType()) {
            case NULL:
                return " NULL";
            case NOT_NULL:
                return " NOT NULL";
            case DEFAULT:
                return " DEFAULT " + toStr(
                        modifier.getExpression(),
                        assist,
                        invokerList
                );
            case AUTO_INCREMENT:
                return ddlAutoIncrementClause();
            case PRIMARY_KEY:
                return " PRIMARY KEY";
            case UNIQUE:
                return " UNIQUE";
            case COMMENT:
                requireMysqlDdlModifier(modifier);
                return " COMMENT " + modifier.getValue();
            case COLLATE:
                requireMysqlDdlModifier(modifier);
                return " COLLATE " + modifier.getValue();
            case CHARACTER_SET:
                requireMysqlDdlModifier(modifier);
                return " CHARACTER SET " + modifier.getValue();
            case ON_UPDATE:
                requireMysqlDdlModifier(modifier);
                return " ON UPDATE " + toStr(
                        modifier.getExpression(),
                        assist,
                        invokerList
                );
            case CHECK:
                return " CHECK " + toStr(
                        modifier.getExpression(),
                        assist,
                        invokerList
                ) + renderCheckEnforced(modifier.getCheckEnforced());
            case REFERENCES:
                return renderColumnReference(
                        modifier.getReference(),
                        assist,
                        invokerList
                );
            case UNSIGNED:
                requireMysqlDdlModifier(modifier);
                return " UNSIGNED";
            case ZEROFILL:
                requireMysqlDdlModifier(modifier);
                return " ZEROFILL";
            case BINARY:
                requireMysqlDdlModifier(modifier);
                return " BINARY";
            case GENERATED:
                return renderDdlGeneratedColumnModifier(
                        modifier,
                        assist,
                        invokerList
                );
            default:
                throw ddlUnsupported("列修饰" + modifier.getType());
        }
    }

    protected String renderColumnReference(
            DdlStatement.ColumnReference reference,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        StringBuilder builder = new StringBuilder(" REFERENCES ")
                .append(toStr(reference.getTable(), assist, invokerList))
                .append('(')
                .append(renderIndexColumns(
                        reference.getColumns(),
                        assist,
                        invokerList
                ))
                .append(')');
        if (reference.getOnDelete() != null) {
            String action = ddlForeignKeyAction(
                    "DELETE",
                    reference.getOnDelete()
            );
            if (action != null) {
                builder.append(" ON DELETE ").append(action);
            }
        }
        if (reference.getOnUpdate() != null) {
            String action = ddlForeignKeyAction(
                    "UPDATE",
                    reference.getOnUpdate()
            );
            if (action != null) {
                builder.append(" ON UPDATE ").append(action);
            }
        }
        return builder.toString();
    }

    protected String renderCheckEnforced(Boolean enforced)
            throws AntlrException {
        if (enforced == null) {
            return "";
        }
        if (!ddlMysqlExtensions()) {
            throw ddlUnsupported("CHECK约束的ENFORCED状态");
        }
        return enforced ? " ENFORCED" : " NOT ENFORCED";
    }

    protected void appendIndexOptions(
            StringBuilder builder,
            List<DdlStatement.TableOption> options
    ) throws AntlrException {
        appendIndexOptions(builder, options, true);
    }

    protected void appendIndexOptions(
            StringBuilder builder,
            List<DdlStatement.TableOption> options,
            boolean includeUsing
    ) throws AntlrException {
        for (DdlStatement.TableOption option : options) {
            if (!includeUsing && "USING".equals(option.getName())) {
                continue;
            }
            if (!ddlMysqlExtensions()) {
                throw ddlUnsupported("索引选项" + option.getName());
            }
            if ("USING".equals(option.getName())) {
                builder.append(" USING ").append(option.getValue());
            } else if ("VISIBLE".equals(option.getName())
                    || "INVISIBLE".equals(option.getName())) {
                builder.append(' ').append(option.getName());
            } else if ("WITH PARSER".equals(option.getName())) {
                builder.append(" WITH PARSER ").append(option.getValue());
            } else if ("COMMENT".equals(option.getName())) {
                builder.append(" COMMENT ").append(option.getValue());
            } else {
                builder.append(' ')
                        .append(option.getName())
                        .append('=')
                        .append(option.getValue());
            }
        }
    }

    /**
     * 渲染生成列。
     *
     * <p>默认实现保留 MySQL 语法；其他关系方言通过覆盖此方法转换。</p>
     */
    protected String renderDdlGeneratedColumnModifier(
            DdlStatement.ColumnModifier modifier,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        requireMysqlDdlModifier(modifier);
        return " GENERATED ALWAYS AS "
                + toStr(modifier.getExpression(), assist, invokerList)
                + (modifier.getStorage() == null
                ? ""
                : " " + modifier.getStorage());
    }

    protected void requireMysqlDdlModifier(
            DdlStatement.ColumnModifier modifier
    ) throws AntlrException {
        if (!ddlMysqlExtensions()) {
            throw ddlUnsupported("列修饰" + modifier.getType());
        }
    }

    protected boolean hasColumnModifier(
            DdlStatement.ColumnDefinition column,
            DdlStatement.ColumnModifier.Type type
    ) {
        for (DdlStatement.ColumnModifier modifier : column.getModifiers()) {
            if (modifier.getType() == type) {
                return true;
            }
        }
        return false;
    }

    protected String renderConstraint(
            DdlStatement.TableConstraint constraint,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        StringBuilder builder = new StringBuilder();
        if (constraint.getName() != null
                && constraint.getType() != DdlStatement.TableConstraint.Type.INDEX) {
            builder.append("CONSTRAINT ")
                    .append(toStr(constraint.getName(), assist, invokerList))
                    .append(' ');
        }
        switch (constraint.getType()) {
            case PRIMARY_KEY:
                builder.append("PRIMARY KEY (")
                        .append(renderIndexColumns(constraint.getColumns(), assist, invokerList))
                        .append(')');
                appendIndexOptions(builder, constraint.getOptions());
                break;
            case UNIQUE:
                builder.append("UNIQUE (")
                        .append(renderIndexColumns(constraint.getColumns(), assist, invokerList))
                        .append(')');
                appendIndexOptions(builder, constraint.getOptions());
                break;
            case INDEX:
                if (!ddlMysqlExtensions()) {
                    throw ddlUnsupported("CREATE TABLE内嵌INDEX");
                }
                String name = constraint.getName() == null
                        ? ""
                        : toStr(constraint.getName(), assist, invokerList) + " ";
                builder.append(constraint.getIndexType() == null
                                ? "KEY"
                                : constraint.getIndexType() + " KEY")
                        .append(' ')
                        .append(name)
                        .append('(')
                        .append(renderIndexColumns(constraint.getColumns(), assist, invokerList))
                        .append(')');
                appendIndexOptions(builder, constraint.getOptions());
                break;
            case FOREIGN_KEY:
                builder.append("FOREIGN KEY (")
                        .append(renderIndexColumns(constraint.getColumns(), assist, invokerList))
                        .append(") REFERENCES ")
                        .append(toStr(constraint.getReferenceTable(), assist, invokerList))
                        .append('(')
                        .append(renderIndexColumns(constraint.getReferenceColumns(), assist, invokerList))
                        .append(')');
                if (constraint.getOnDelete() != null) {
                    String action = ddlForeignKeyAction(
                            "DELETE",
                            constraint.getOnDelete()
                    );
                    if (action != null) {
                        builder.append(" ON DELETE ").append(action);
                    }
                }
                if (constraint.getOnUpdate() != null) {
                    String action = ddlForeignKeyAction(
                            "UPDATE",
                            constraint.getOnUpdate()
                    );
                    if (action != null) {
                        builder.append(" ON UPDATE ").append(action);
                    }
                }
                break;
            case CHECK:
                builder.append("CHECK ")
                        .append(toStr(
                                constraint.getCheckExpression(),
                                assist,
                                invokerList
                        ))
                        .append(renderCheckEnforced(
                                constraint.getCheckEnforced()
                        ));
                break;
            default:
                throw new AntlrException("未知表约束：" + constraint.getType());
        }
        return builder.toString();
    }

    protected String renderIndexColumns(
            List<DdlStatement.IndexColumn> columns,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < columns.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            DdlStatement.IndexColumn column = columns.get(i);
            if (column.getExpression() != null) {
                if (!ddlSupportsIndexExpression()) {
                    throw ddlUnsupported("函数索引表达式");
                }
                if (column.getLength() != null) {
                    throw ddlUnsupported("函数索引前缀长度");
                }
                builder.append(toStr(
                        column.getExpression(),
                        assist,
                        invokerList
                ));
            } else {
                builder.append(toStr(
                        column.getName(),
                        assist,
                        invokerList
                ));
            }
            if (column.getLength() != null) {
                if (!ddlSupportsIndexPrefixLength()) {
                    throw ddlUnsupported("索引前缀长度");
                }
                builder.append(column.getLength());
            }
            if (column.getDirection() != null) {
                builder.append(' ').append(column.getDirection());
            }
        }
        return builder.toString();
    }

    protected void appendTableOptions(
            StringBuilder builder,
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        appendTableOptions(builder, statement, assist, invokerList, true);
    }

    protected void appendTableOptions(
            StringBuilder builder,
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList,
            boolean includeUsing
    ) throws AntlrException {
        for (DdlStatement.TableOption option : statement.getTableOptions()) {
            if (!includeUsing && "USING".equals(option.getName())) {
                continue;
            }
            if (!ddlMysqlExtensions()) {
                throw ddlUnsupported("DDL表选项" + option.getName());
            }
            if ("USING".equals(option.getName())) {
                builder.append(" USING ").append(option.getValue());
            } else {
                builder.append(' ')
                        .append(option.getName().replace('_', ' '))
                        .append('=')
                        .append(option.getValue());
            }
        }
    }

    protected String renderCreateIndex(
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (!ddlSupportsCreateIndex()) {
            throw ddlUnsupported("CREATE INDEX");
        }
        StringBuilder builder = new StringBuilder("CREATE ");
        if (statement.isUnique()) {
            builder.append("UNIQUE ");
        }
        if (statement.getIndexType() != null) {
            if (!ddlMysqlExtensions()) {
                throw ddlUnsupported("CREATE " + statement.getIndexType() + " INDEX");
            }
            builder.append(statement.getIndexType()).append(' ');
        }
        builder.append("INDEX ");
        if (statement.isIfNotExists()) {
            if (!ddlSupportsCreateIndexIfNotExists()) {
                throw ddlUnsupported("CREATE INDEX IF NOT EXISTS");
            }
            builder.append("IF NOT EXISTS ");
        }
        builder.append(toStr(statement.getName(), assist, invokerList));
        for (DdlStatement.TableOption option : statement.getTableOptions()) {
            if ("USING".equals(option.getName())) {
                if (!ddlMysqlExtensions()) {
                    throw ddlUnsupported("CREATE INDEX USING");
                }
                builder.append(" USING ").append(option.getValue());
            }
        }
        builder.append(" ON ")
                .append(toStr(statement.getTargetTable(), assist, invokerList))
                .append('(')
                .append(renderIndexColumns(statement.getIndexColumns(), assist, invokerList))
                .append(')');
        appendIndexOptions(builder, statement.getTableOptions(), false);
        return builder.toString();
    }

    protected String renderDropIndex(
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (!ddlSupportsDropIndex()) {
            throw ddlUnsupported("DROP INDEX");
        }
        StringBuilder builder = new StringBuilder("DROP INDEX ");
        if (statement.isIfExists()) {
            if (!ddlSupportsDropIndexIfExists()) {
                throw ddlUnsupported("DROP INDEX IF EXISTS");
            }
            builder.append("IF EXISTS ");
        }
        builder.append(toStr(statement.getName(), assist, invokerList));
        if (statement.getTargetTable() != null
                && ddlDropIndexUsesOnTable()) {
            builder.append(" ON ")
                    .append(toStr(statement.getTargetTable(), assist, invokerList));
        }
        return builder.toString();
    }

    protected String renderRenameTable(
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (!ddlSupportsRenameTable()) {
            throw ddlUnsupported("RENAME TABLE");
        }
        List<DdlStatement.RenameTable> renameTables =
                statement.getRenameTables();
        if (renameTables.isEmpty()) {
            throw new AntlrException("RENAME TABLE至少需要一组表名");
        }
        if (!ddlRenameTableUsesAlterTable()) {
            StringBuilder builder = new StringBuilder("RENAME TABLE ");
            for (int i = 0; i < renameTables.size(); i++) {
                if (i > 0) {
                    builder.append(',');
                }
                DdlStatement.RenameTable renameTable =
                        renameTables.get(i);
                builder.append(toStr(
                                renameTable.getOldName(),
                                assist,
                                invokerList
                        ))
                        .append(" TO ")
                        .append(toStr(
                                renameTable.getNewName(),
                                assist,
                                invokerList
                        ));
            }
            return builder.toString();
        }
        if (renameTables.size() > 1) {
            throw ddlUnsupported("RENAME TABLE多表列表");
        }
        DdlStatement.RenameTable renameTable = renameTables.get(0);
        if (!(renameTable.getNewName() instanceof SymbolStatement)) {
            throw ddlUnsupported("带模式的RENAME TABLE新表名");
        }
        return "ALTER TABLE "
                + toStr(renameTable.getOldName(), assist, invokerList)
                + " RENAME TO "
                + toStr(renameTable.getNewName(), assist, invokerList);
    }

    protected String renderCreateView(
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (!ddlSupportsCreateView()) {
            throw ddlUnsupported("CREATE VIEW");
        }
        if (statement.isReplace() && !ddlSupportsReplaceView()) {
            throw ddlUnsupported("CREATE OR REPLACE VIEW");
        }
        StringBuilder builder =
                createViewPrefix(statement);
        appendViewBody(builder, statement, assist, invokerList);
        return builder.toString();
    }

    protected String renderAlterView(
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (!ddlSupportsAlterView()) {
            throw ddlUnsupported("ALTER VIEW");
        }
        StringBuilder builder = alterViewPrefix(statement);
        appendViewBody(builder, statement, assist, invokerList);
        return builder.toString();
    }

    private StringBuilder createViewPrefix(DdlStatement statement)
            throws AntlrException {
        if (!hasViewAttributes(statement)) {
            return new StringBuilder(
                    ddlViewCreatePrefix(statement.isReplace())
            );
        }
        if (!ddlMysqlExtensions()) {
            throw new AntlrException(
                    getName() + "方言不支持MySQL视图属性"
            );
        }
        StringBuilder builder = new StringBuilder(
                statement.isReplace()
                        ? "CREATE OR REPLACE "
                        : "CREATE "
        );
        appendViewAttributes(builder, statement);
        return builder.append("VIEW ");
    }

    private StringBuilder alterViewPrefix(DdlStatement statement)
            throws AntlrException {
        if (!hasViewAttributes(statement)) {
            return new StringBuilder(ddlViewAlterPrefix());
        }
        if (!ddlMysqlExtensions()) {
            throw new AntlrException(
                    getName() + "方言不支持MySQL视图属性"
            );
        }
        StringBuilder builder = new StringBuilder("ALTER ");
        appendViewAttributes(builder, statement);
        return builder.append("VIEW ");
    }

    private boolean hasViewAttributes(DdlStatement statement) {
        return statement.getViewAlgorithm() != null
                || statement.getViewDefiner() != null
                || statement.getViewSqlSecurity() != null;
    }

    private void appendViewAttributes(
            StringBuilder builder,
            DdlStatement statement
    ) {
        if (statement.getViewAlgorithm() != null) {
            builder.append("ALGORITHM=")
                    .append(statement.getViewAlgorithm())
                    .append(' ');
        }
        if (statement.getViewDefiner() != null) {
            builder.append("DEFINER=")
                    .append(statement.getViewDefiner())
                    .append(' ');
        }
        if (statement.getViewSqlSecurity() != null) {
            builder.append("SQL SECURITY ")
                    .append(statement.getViewSqlSecurity())
                    .append(' ');
        }
    }

    protected void appendViewBody(
            StringBuilder builder,
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        builder.append(toStr(statement.getName(), assist, invokerList));
        if (!statement.getViewColumns().isEmpty()) {
            builder.append('(');
            for (int i = 0; i < statement.getViewColumns().size(); i++) {
                if (i > 0) {
                    builder.append(',');
                }
                builder.append(toStr(
                        statement.getViewColumns().get(i),
                        assist,
                        invokerList
                ));
            }
            builder.append(')');
        }
        builder.append(" AS ")
                .append(toStr(statement.getQuery(), assist, invokerList));
        if (statement.getCheckOption() != null) {
            if (!ddlSupportsViewCheckOption()) {
                throw ddlUnsupported("VIEW WITH CHECK OPTION");
            }
            builder.append(
                    ddlViewCheckOptionSuffix(statement.getCheckOption())
            );
        }
    }

    protected String ddlViewCreatePrefix(boolean replace) {
        return replace
                ? "CREATE OR REPLACE VIEW "
                : "CREATE VIEW ";
    }

    protected String ddlViewAlterPrefix() {
        return "ALTER VIEW ";
    }

    protected String ddlViewCheckOptionSuffix(String checkOption)
            throws AntlrException {
        return " WITH " + checkOption + " CHECK OPTION";
    }

    protected String renderDropView(
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (!ddlSupportsDropView()) {
            throw ddlUnsupported("DROP VIEW");
        }
        StringBuilder builder = new StringBuilder("DROP VIEW ");
        if (statement.isIfExists()) {
            if (!ddlSupportsIfExists()) {
                throw ddlUnsupported("DROP VIEW IF EXISTS");
            }
            builder.append("IF EXISTS ");
        }
        List<Statement> names = statement.getNames();
        if (names.size() > 1 && !ddlSupportsMultipleDropViews()) {
            throw ddlUnsupported("DROP VIEW多表列表");
        }
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(toStr(names.get(i), assist, invokerList));
        }
        if (statement.getBehavior() != null) {
            if (!ddlSupportsDropViewCascade()) {
                throw ddlUnsupported("DROP VIEW " + statement.getBehavior());
            }
            builder.append(' ').append(statement.getBehavior());
        }
        return builder.toString();
    }

    protected String renderAlterDatabase(
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (!ddlSupportsAlterDatabase()) {
            throw ddlUnsupported("ALTER DATABASE");
        }
        StringBuilder builder = new StringBuilder("ALTER DATABASE");
        if (statement.getName() != null) {
            builder.append(' ')
                    .append(toStr(
                            statement.getName(),
                            assist,
                            invokerList
                    ));
        }
        appendTableOptions(builder, statement, assist, invokerList);
        return builder.toString();
    }

    protected String renderDropTable(
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (!ddlSupportsDropTable()) {
            throw ddlUnsupported("DROP TABLE");
        }
        StringBuilder builder = new StringBuilder("DROP ");
        if (statement.isTemporary()) {
            if (!ddlSupportsTemporaryDropTable()) {
                throw ddlUnsupported("DROP TEMPORARY TABLE");
            }
            builder.append("TEMPORARY ");
        }
        builder.append("TABLE ");
        if (statement.isIfExists()) {
            if (!ddlSupportsIfExists()) {
                throw ddlUnsupported("DROP TABLE IF EXISTS");
            }
            builder.append("IF EXISTS ");
        }
        List<Statement> names = statement.getNames();
        if (names.size() > 1 && !ddlSupportsMultipleDropTables()) {
            throw ddlUnsupported("DROP TABLE多表列表");
        }
        if (statement.getBehavior() != null && !ddlSupportsCascade()) {
            throw ddlUnsupported("DROP TABLE " + statement.getBehavior());
        }
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(toStr(names.get(i), assist, invokerList));
        }
        if (statement.getBehavior() != null) {
            builder.append(' ').append(statement.getBehavior());
        }
        return builder.toString();
    }

    protected String renderTruncateTable(
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (!ddlSupportsTruncate()) {
            throw ddlUnsupported("TRUNCATE TABLE");
        }
        return "TRUNCATE TABLE "
                + toStr(statement.getName(), assist, invokerList);
    }

    protected String renderAlterTable(
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (!ddlSupportsAlterTable()) {
            throw ddlUnsupported("ALTER TABLE");
        }
        if (statement.getAlterActions().size() > 1
                && !ddlSupportsMultipleAlterActions()) {
            throw ddlUnsupported("ALTER TABLE多操作");
        }
        if (statement.getAlterActions().isEmpty()
                && !ddlKeepAlterExecutionOptions()
                && onlyAlterExecutionOptions(statement)) {
            throw ddlUnsupported("仅包含ALGORITHM/LOCK的ALTER TABLE");
        }
        StringBuilder builder = new StringBuilder("ALTER TABLE ")
                .append(toStr(statement.getName(), assist, invokerList))
                .append(' ');
        String separator = ddlAlterActionSeparator();
        for (int i = 0; i < statement.getAlterActions().size(); i++) {
            if (i > 0) {
                builder.append(separator);
            }
            builder.append(renderAlterAction(
                    statement.getAlterActions().get(i),
                    assist,
                    invokerList
            ));
        }
        if (ddlKeepAlterExecutionOptions()) {
            boolean hasPart = !statement.getAlterActions().isEmpty();
            for (DdlStatement.TableOption option
                    : statement.getTableOptions()) {
                if (hasPart) {
                    builder.append(separator);
                }
                appendAlterTableOption(builder, option);
                hasPart = true;
            }
        } else {
            for (DdlStatement.TableOption option
                    : statement.getTableOptions()) {
                if (!isAlterExecutionOption(option)) {
                    throw ddlUnsupported(
                            "ALTER TABLE表选项" + option.getName()
                    );
                }
            }
        }
        return builder.toString();
    }

    private boolean onlyAlterExecutionOptions(DdlStatement statement) {
        for (DdlStatement.TableOption option
                : statement.getTableOptions()) {
            if (!isAlterExecutionOption(option)) {
                return false;
            }
        }
        return true;
    }

    private boolean isAlterExecutionOption(
            DdlStatement.TableOption option
    ) {
        return "ALGORITHM".equals(option.getName())
                || "LOCK".equals(option.getName());
    }

    private void appendAlterTableOption(
            StringBuilder builder,
            DdlStatement.TableOption option
    ) {
        if (!isAlterExecutionOption(option)
                && "CHARACTER_SET".equals(option.getName())) {
            builder.append("CHARACTER SET");
        } else {
            builder.append(option.getName().replace('_', ' '));
        }
        builder.append('=').append(option.getValue());
    }

    protected String renderAlterAction(
            DdlStatement.AlterAction action,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        switch (action.getType()) {
            case ADD_COLUMN:
                StringBuilder add = new StringBuilder(ddlAddColumnKeyword())
                        .append(' ')
                        .append(renderColumn(action.getColumn(), assist, invokerList));
                if (action.getPosition() != null) {
                    if (!ddlSupportsColumnPosition()) {
                        throw ddlUnsupported("ALTER TABLE列位置");
                    }
                    add.append(renderColumnPosition(
                            action.getPosition(),
                            assist,
                            invokerList
                    ));
                }
                return add.toString();
            case DROP_COLUMN:
                return "DROP COLUMN " + toStr(action.getName(), assist, invokerList);
            case MODIFY_COLUMN:
                if (!ddlSupportsModifyColumn()) {
                    throw ddlUnsupported("ALTER TABLE MODIFY COLUMN");
                }
                if (action.getPosition() != null
                        && !ddlSupportsColumnPosition()) {
                    throw ddlUnsupported("ALTER TABLE列位置");
                }
                return renderModifyColumn(action, assist, invokerList);
            case CHANGE_COLUMN:
                if (!ddlSupportsChangeColumn()) {
                    throw ddlUnsupported("ALTER TABLE CHANGE COLUMN");
                }
                if (action.getPosition() != null
                        && !ddlSupportsColumnPosition()) {
                    throw ddlUnsupported("ALTER TABLE列位置");
                }
                return renderChangeColumn(action, assist, invokerList);
            case RENAME_COLUMN:
                if (!ddlSupportsRenameColumn()) {
                    throw ddlUnsupported("ALTER TABLE RENAME COLUMN");
                }
                return "RENAME COLUMN "
                        + toStr(action.getName(), assist, invokerList)
                        + " TO "
                        + toStr(action.getNewName(), assist, invokerList);
            case RENAME_TABLE:
                if (!ddlSupportsRenameTable()) {
                    throw ddlUnsupported("ALTER TABLE RENAME");
                }
                return "RENAME TO " + toStr(action.getNewName(), assist, invokerList);
            case RENAME_INDEX:
                if (!ddlSupportsAlterRenameIndex()) {
                    throw ddlUnsupported("ALTER TABLE RENAME INDEX");
                }
                return "RENAME INDEX "
                        + toStr(action.getName(), assist, invokerList)
                        + " TO "
                        + toStr(action.getNewName(), assist, invokerList);
            case ADD_CONSTRAINT:
                if (!ddlSupportsAddConstraint()) {
                    throw ddlUnsupported("ALTER TABLE ADD CONSTRAINT");
                }
                return "ADD " + renderConstraint(
                        action.getConstraint(),
                        assist,
                        invokerList
                );
            case DROP_CONSTRAINT:
                if (!ddlSupportsDropConstraint()) {
                    throw ddlUnsupported("ALTER TABLE DROP CONSTRAINT");
                }
                return "DROP CONSTRAINT " + toStr(action.getName(), assist, invokerList);
            case DROP_INDEX:
                if (!ddlSupportsAlterDropIndex()) {
                    throw ddlUnsupported("ALTER TABLE DROP INDEX");
                }
                return "DROP INDEX " + toStr(action.getName(), assist, invokerList);
            case DROP_PRIMARY_KEY:
                if (!ddlSupportsDropPrimaryKey()) {
                    throw ddlUnsupported("ALTER TABLE DROP PRIMARY KEY");
                }
                return "DROP PRIMARY KEY";
            case DROP_FOREIGN_KEY:
                if (!ddlSupportsDropForeignKey()) {
                    throw ddlUnsupported("ALTER TABLE DROP FOREIGN KEY");
                }
                String constraintName = toStr(action.getName(), assist, invokerList);
                return ddlDropForeignKeyAsConstraint()
                        ? "DROP CONSTRAINT " + constraintName
                        : "DROP FOREIGN KEY " + constraintName;
            case ALTER_SET_DEFAULT:
                if (!ddlSupportsAlterColumnDefault()) {
                    throw ddlUnsupported("ALTER COLUMN SET DEFAULT");
                }
                return "ALTER COLUMN "
                        + toStr(action.getName(), assist, invokerList)
                        + " SET DEFAULT "
                        + toStr(
                        action.getDefaultValue(),
                        assist,
                        invokerList
                );
            case ALTER_DROP_DEFAULT:
                if (!ddlSupportsAlterColumnDefault()) {
                    throw ddlUnsupported("ALTER COLUMN DROP DEFAULT");
                }
                return "ALTER COLUMN "
                        + toStr(action.getName(), assist, invokerList)
                        + " DROP DEFAULT";
            case ALTER_INDEX_VISIBILITY:
                if (!ddlMysqlExtensions()) {
                    throw ddlUnsupported("ALTER INDEX VISIBLE/INVISIBLE");
                }
                return "ALTER INDEX "
                        + toStr(action.getName(), assist, invokerList)
                        + " "
                        + action.getVisibility();
            case CONVERT_CHARSET:
                if (!ddlMysqlExtensions()) {
                    throw ddlUnsupported("ALTER TABLE CONVERT TO CHARACTER SET");
                }
                StringBuilder convert =
                        new StringBuilder("CONVERT TO CHARACTER SET ")
                                .append(action.getCharacterSet());
                if (action.getCollation() != null) {
                    convert.append(" COLLATE ")
                            .append(action.getCollation());
                }
                return convert.toString();
            case ADD_PARTITION:
                requirePartitionOperation();
                return "ADD PARTITION "
                        + renderPartitionDefinitions(
                        action.getPartitions(),
                        assist,
                        invokerList
                );
            case DROP_PARTITION:
                requirePartitionOperation();
                return "DROP PARTITION "
                        + renderPartitionNameList(
                        action.getNames(),
                        assist,
                        invokerList
                );
            case REORGANIZE_PARTITION:
                requirePartitionOperation();
                return "REORGANIZE PARTITION "
                        + renderPartitionNameList(
                        action.getNames(),
                        assist,
                        invokerList
                )
                        + " INTO "
                        + renderPartitionDefinitions(
                        action.getPartitions(),
                        assist,
                        invokerList
                );
            case TRUNCATE_PARTITION:
                requirePartitionOperation();
                return "TRUNCATE PARTITION "
                        + renderPartitionNameList(
                        action.getNames(),
                        assist,
                        invokerList
                );
            default:
                throw new AntlrException("不支持的ALTER TABLE动作：" + action.getType());
        }
    }

    private void requirePartitionOperation() throws AntlrException {
        if (!ddlSupportsPartitioning()) {
            throw ddlUnsupported("ALTER TABLE分区操作");
        }
    }

    protected String renderPartitionNameList(
            List<Statement> names,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < names.size(); i++) {
            if (i > 0) {
                builder.append(',');
            }
            builder.append(toStr(names.get(i), assist, invokerList));
        }
        return builder.toString();
    }

    protected String renderModifyColumn(
            DdlStatement.AlterAction action,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        String modify = ddlModifyColumnKeyword()
                + " "
                + renderColumn(action.getColumn(), assist, invokerList);
        if (action.getPosition() != null) {
            modify += renderColumnPosition(
                    action.getPosition(),
                    assist,
                    invokerList
            );
        }
        return modify;
    }

    protected String renderChangeColumn(
            DdlStatement.AlterAction action,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        String change = "CHANGE COLUMN "
                + toStr(action.getName(), assist, invokerList)
                + " "
                + renderColumn(action.getColumn(), assist, invokerList);
        if (action.getPosition() != null) {
            change += renderColumnPosition(
                    action.getPosition(),
                    assist,
                    invokerList
            );
        }
        return change;
    }

    protected String renderColumnPosition(
            DdlStatement.ColumnPosition position,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return position.isFirst()
                ? " FIRST"
                : " AFTER " + toStr(
                position.getColumn(),
                assist,
                invokerList
        );
    }

    protected boolean ddlStandardSupported() {
        return true;
    }

    protected boolean ddlSupportsCreateTable() {
        return ddlStandardSupported();
    }

    protected boolean ddlSupportsAlterTable() {
        return ddlStandardSupported();
    }

    protected boolean ddlSupportsDropTable() {
        return ddlStandardSupported();
    }

    protected boolean ddlSupportsCreateIndex() {
        return ddlStandardSupported();
    }

    protected boolean ddlSupportsCreateView() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlSupportsAlterView() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlSupportsReplaceView() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlSupportsViewCheckOption() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlSupportsDropView() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlSupportsMultipleDropViews() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlSupportsDropViewCascade() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlSupportsAlterDatabase() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlSupportsCreateTableLike() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlSupportsPartitioning() {
        return ddlMysqlExtensions();
    }

    protected String ddlCreateTableLikeSuffix(
            Statement sourceTable,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return " LIKE " + toStr(sourceTable, assist, invokerList);
    }

    protected boolean ddlSupportsCreateTableAsSelect() {
        return ddlStandardSupported();
    }

    protected boolean ddlSupportsCreateTableColumnsWithQuery() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlSupportsDropIndex() {
        return ddlStandardSupported();
    }

    protected boolean ddlMysqlExtensions() {
        return true;
    }

    protected boolean ddlSupportsIfNotExists() {
        return true;
    }

    protected boolean ddlSupportsCreateDatabaseIfNotExists() {
        return ddlSupportsIfNotExists();
    }

    protected boolean ddlSupportsIfExists() {
        return true;
    }

    protected boolean ddlSupportsDropIndexIfExists() {
        return true;
    }

    protected boolean ddlSupportsCascade() {
        return true;
    }

    protected boolean ddlSupportsCreateIndexIfNotExists() {
        return false;
    }

    protected boolean ddlDropIndexUsesOnTable() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlSupportsTemporaryCreateTable() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlSupportsTemporaryDropTable() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlSupportsColumnPosition() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlSupportsIndexPrefixLength() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlSupportsIndexExpression() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlSupportsRenameColumn() {
        return true;
    }

    protected boolean ddlSupportsRenameTable() {
        return true;
    }

    protected boolean ddlRenameTableUsesAlterTable() {
        return !ddlMysqlExtensions();
    }

    protected boolean ddlSupportsRenameIndex() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlSupportsAlterRenameIndex() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlSupportsMultipleDropTables() {
        return true;
    }

    protected boolean ddlSupportsDatabaseDdl() {
        return true;
    }

    protected boolean ddlSupportsTruncate() {
        return ddlStandardSupported();
    }

    protected boolean ddlSupportsModifyColumn() {
        return ddlStandardSupported();
    }

    protected boolean ddlSupportsChangeColumn() {
        return true;
    }

    protected boolean ddlSupportsAlterDropIndex() {
        return true;
    }

    protected boolean ddlSupportsDropPrimaryKey() {
        return true;
    }

    protected boolean ddlSupportsDropForeignKey() {
        return true;
    }

    protected boolean ddlSupportsAlterColumnDefault() {
        return ddlMysqlExtensions();
    }

    protected boolean ddlDropForeignKeyAsConstraint() {
        return !ddlMysqlExtensions();
    }

    protected boolean ddlSupportsAddConstraint() {
        return ddlStandardSupported();
    }

    protected boolean ddlSupportsDropConstraint() {
        return ddlStandardSupported();
    }

    protected boolean ddlSupportsMultipleAlterActions() {
        return ddlStandardSupported();
    }

    protected String ddlAlterActionSeparator() {
        return ddlMysqlExtensions() ? "," : " ";
    }

    protected boolean ddlKeepAlterExecutionOptions() {
        return ddlMysqlExtensions();
    }

    protected String ddlModifyColumnKeyword() {
        return "MODIFY COLUMN";
    }

    protected String ddlTypeName(String typeName) throws AntlrException {
        return typeName;
    }

    protected String ddlTypeSuffix(String typeName, String suffix)
            throws AntlrException {
        return suffix;
    }

    protected String ddlAutoIncrementClause() throws AntlrException {
        return " AUTO_INCREMENT";
    }

    protected boolean ddlAutoIncrementBeforeModifiers() {
        return false;
    }

    protected String ddlForeignKeyAction(String event, String action)
            throws AntlrException {
        return action;
    }

    protected String ddlAddColumnKeyword() {
        return "ADD COLUMN";
    }

    protected AntlrException ddlUnsupported(String feature) {
        return new AntlrException(getName() + "方言不支持" + feature);
    }
}
