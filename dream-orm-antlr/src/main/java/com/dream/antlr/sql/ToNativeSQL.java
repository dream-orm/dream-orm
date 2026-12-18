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
        return statement.getOperator()
                + (statement.isAll() ? " ALL " : " ")
                + toStr(statement.getStatement(), assist, invokerList);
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
}
