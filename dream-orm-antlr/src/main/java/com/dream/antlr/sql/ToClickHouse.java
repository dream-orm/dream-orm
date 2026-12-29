package com.dream.antlr.sql;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.*;

import java.util.ArrayList;
import java.util.List;

/**
 * ClickHouse 方言。
 * 将 MySQL 风格聚合、字符串和日期函数改写为 ClickHouse 的 UTF-8 与数组表达式，
 * 无法保持语义的 MySQL 扩展会明确拒绝。
 */
public class ToClickHouse extends ToPubSQL {
    @Override
    protected boolean supportsNaturalJoin() {
        return true;
    }

    @Override
    protected boolean supportsNaturalFullJoin() {
        return true;
    }

    @Override
    protected boolean supportsJoinUsing() {
        return true;
    }

    @Override
    protected String toString(InsertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkInsertStatement(statement);
        Statement columns = statement.getColumns();
        return "INSERT INTO " + toStr(statement.getTable(), assist, invokerList) + (columns != null ? toStr(columns, assist, invokerList) : " ") + toStr(statement.getValues(), assist, invokerList);

    }

    @Override
    protected String toString(ReplaceIntoStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkReplaceStatement(statement);
        Statement columns = statement.getColumns();
        return "INSERT INTO " + toStr(statement.getTable(), assist, invokerList) + (columns != null ? toStr(columns, assist, invokerList) : " ") + toStr(statement.getValues(), assist, invokerList);

    }

    @Override
    protected String toString(SymbolStatement.SingleMarkStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "\"" + statement.getValue().replace("\"", "\"\"") + "\"";
    }

    @Override
    protected String toString(FunctionStatement.GroupConcatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        boolean distinct = statement.isDistinct();
        Statement order = statement.getOrder();
        Statement separator = statement.getSeparator();
        Statement paramsStatement = statement.getParamsStatement();
        if (paramsStatement instanceof ListColumnStatement) {
            Statement[] columnList = ((ListColumnStatement) paramsStatement).getColumnList();
            if (columnList.length > 1) {
                FunctionStatement.ConcatStatement concatStatement = new FunctionStatement.ConcatStatement();
                concatStatement.setParamsStatement(statement.getParamsStatement());
                paramsStatement = concatStatement;
            }
        }
        if (distinct && order != null) {
            throw new AntlrException(
                    "ClickHouse方言无法无损翻译同时使用DISTINCT和ORDER BY的GROUP_CONCAT"
            );
        }
        // ClickHouse 的聚合函数不能直接接收 SQL ORDER BY，先用排序键构造元组数组。
        List<Statement> orderExpressions = new ArrayList<>();
        List<Boolean> descending = new ArrayList<>();
        collectOrderExpressions(order, orderExpressions, descending);
        if (!descending.isEmpty()) {
            boolean firstDirection = descending.get(0);
            for (Boolean direction : descending) {
                if (!direction.equals(firstDirection)) {
                    throw new AntlrException(
                            "ClickHouse方言无法无损翻译混合升降序的GROUP_CONCAT ORDER BY"
                    );
                }
            }
        }
        String firstArray = clickHouseGroupArray(
                paramsStatement,
                orderExpressions,
                descending,
                distinct,
                assist,
                invokerList
        );
        String secondArray = clickHouseGroupArray(
                paramsStatement,
                orderExpressions,
                descending,
                distinct,
                assist,
                invokerList
        );
        // 空聚合结果在 MySQL 中返回 NULL，而空数组拼接会得到空字符串，需要显式区分。
        StringBuilder builder = new StringBuilder("if(empty(")
                .append(firstArray)
                .append("),NULL,arrayStringConcat(")
                .append(secondArray)
                .append(",");
        if (separator != null) {
            builder.append(toStr(separator, assist, invokerList));
        } else {
            builder.append("','");
        }
        builder.append("))");
        return builder.toString();
    }

    /**
     * 基于 groupArray 实现 MySQL GROUP_CONCAT。
     * 先过滤 NULL，再把值转成文本；存在排序项时构造 (值, 排序键...) 元组并按指定方向排序。
     */
    private String clickHouseGroupArray(
            Statement paramsStatement,
            List<Statement> orderExpressions,
            List<Boolean> descending,
            boolean distinct,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        StringBuilder builder = new StringBuilder(
                "arrayMap(x -> ifNull(x,''),"
                        + "arrayFilter(x -> isNotNull(x),"
        );
        if (orderExpressions.isEmpty()) {
            builder.append(distinct ? "groupUniqArray(" : "groupArray(")
                    .append("toString(")
                    .append(toStr(paramsStatement, assist, invokerList))
                    .append("))");
        } else {
            builder.append("arrayMap(x -> x.1,")
                    .append(descending.get(0)
                            ? "arrayReverseSort("
                            : "arraySort(")
                    .append("x -> ");
            if (orderExpressions.size() == 1) {
                builder.append("x.2");
            } else {
                builder.append("(");
                for (int i = 0; i < orderExpressions.size(); i++) {
                    if (i > 0) {
                        builder.append(",");
                    }
                    builder.append("x.").append(i + 2);
                }
                builder.append(")");
            }
            builder.append(",groupArray((toString(")
                    .append(toStr(paramsStatement, assist, invokerList))
                    .append(")");
            for (Statement orderExpression : orderExpressions) {
                builder.append(",")
                        .append(toStr(orderExpression, assist, invokerList));
            }
            builder.append("))))");
        }
        return builder.append("))").toString();
    }

    private void collectOrderExpressions(
            Statement order,
            List<Statement> expressions,
            List<Boolean> descending
    ) {
        if (order == null) {
            return;
        }
        Statement source = order instanceof OrderStatement
                ? ((OrderStatement) order).getStatement()
                : order;
        Statement[] sortStatements = source instanceof ListColumnStatement
                ? ((ListColumnStatement) source).getColumnList()
                : new Statement[]{source};
        for (Statement sortStatement : sortStatements) {
            if (sortStatement instanceof OrderStatement.AscStatement) {
                expressions.add(
                        ((OrderStatement.AscStatement) sortStatement).getSort()
                );
                descending.add(false);
            } else if (sortStatement instanceof OrderStatement.DescStatement) {
                expressions.add(
                        ((OrderStatement.DescStatement) sortStatement).getSort()
                );
                descending.add(true);
            } else {
                expressions.add(sortStatement);
                descending.add(false);
            }
        }
    }

    private Integer integerLiteral(Statement statement) {
        if (!(statement instanceof SymbolStatement.NumberStatement)) {
            return null;
        }
        try {
            return Integer.valueOf(
                    ((SymbolStatement.NumberStatement) statement).getValue()
            );
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    @Override
    protected String toString(FunctionStatement.InStrStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "positionUTF8(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    /*
     * ClickHouse 建表必须显式声明 MergeTree 等表引擎和排序键，无法从普通
     * MySQL 建表语义无损推导。因此只放行数据库、单表删除和截断语句。
     */
    @Override
    protected boolean ddlSupportsDatabaseDdl() {
        return true;
    }

    @Override
    protected boolean ddlSupportsIfNotExists() {
        return true;
    }

    @Override
    protected boolean ddlSupportsCreateDatabaseIfNotExists() {
        return true;
    }

    @Override
    protected boolean ddlSupportsIfExists() {
        return true;
    }

    @Override
    protected boolean ddlSupportsDropTable() {
        return true;
    }

    @Override
    protected boolean ddlSupportsTruncate() {
        return true;
    }

    @Override
    protected String toString(FunctionStatement.FindInSetStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return "CASE WHEN "
                + toStr(columnList[0], assist, invokerList)
                + " IS NULL OR "
                + toStr(columnList[1], assist, invokerList)
                + " IS NULL THEN NULL WHEN "
                + "ifNull(toString("
                + toStr(columnList[1], assist, invokerList)
                + "),'')='' THEN 0 ELSE indexOf(splitByChar(',',ifNull(toString("
                + toStr(columnList[1], assist, invokerList)
                + "),'')),ifNull(toString("
                + toStr(columnList[0], assist, invokerList)
                + "),'')) END";
    }

    @Override
    protected String toString(FunctionStatement.LocateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length == 2) {
            return "positionUTF8(toString("
                    + toStr(columnList[1], assist, invokerList)
                    + "),toString("
                    + toStr(columnList[0], assist, invokerList)
                    + "))";
        }
        Integer position = integerLiteral(columnList[2]);
        if (position != null && position <= 0) {
            return "CASE WHEN "
                    + toStr(columnList[0], assist, invokerList)
                    + " IS NULL OR "
                    + toStr(columnList[1], assist, invokerList)
                    + " IS NULL THEN NULL ELSE 0 END";
        }
        if (position == null) {
            return "CASE WHEN "
                    + toStr(columnList[2], assist, invokerList)
                    + " IS NULL OR "
                    + toStr(columnList[0], assist, invokerList)
                    + " IS NULL OR "
                    + toStr(columnList[1], assist, invokerList)
                    + " IS NULL THEN NULL WHEN "
                    + toStr(columnList[2], assist, invokerList)
                    + "<=0 THEN 0 ELSE positionUTF8(toString("
                    + toStr(columnList[1], assist, invokerList)
                    + "),toString("
                    + toStr(columnList[0], assist, invokerList)
                    + "),"
                    + toStr(columnList[2], assist, invokerList)
                    + ") END";
        }
        return "positionUTF8(toString("
                + toStr(columnList[1], assist, invokerList)
                + "),toString("
                + toStr(columnList[0], assist, invokerList)
                + "),"
                + toStr(columnList[2], assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(FunctionStatement.LcaseStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "lowerUTF8(toString("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + "))";
    }

    @Override
    protected String toString(FunctionStatement.UcaseStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "upperUTF8(toString("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + "))";
    }

    @Override
    protected String toString(FunctionStatement.LowerStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "lowerUTF8(toString("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + "))";
    }

    @Override
    protected String toString(FunctionStatement.UpperStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "upperUTF8(toString("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + "))";
    }

    @Override
    protected String toString(FunctionStatement.ReplaceStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return "replaceAll(toString("
                + toStr(columnList[0], assist, invokerList)
                + "),toString("
                + toStr(columnList[1], assist, invokerList)
                + "),toString("
                + toStr(columnList[2], assist, invokerList)
                + "))";
    }

    @Override
    protected String toString(FunctionStatement.DateForMatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        String pattern = literalDateFormat(columnList[1], "DATE_FORMAT");
        return "formatDateTime(" + toStr(columnList[0], assist, invokerList) + "," + pattern + ")";
    }

    @Override
    protected String toString(FunctionStatement.ToCharStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length == 1) {
            return "toString("
                    + toStr(columnList[0], assist, invokerList)
                    + ")";
        }
        String pattern = clickHouseOracleDateFormat(
                columnList[1],
                "TO_CHAR"
        );
        return "formatDateTime("
                + toStr(columnList[0], assist, invokerList)
                + "," + pattern + ")";
    }

    @Override
    protected String toString(FunctionStatement.ToNumberStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length > 1) {
            throw new AntlrException(
                    "ClickHouse方言无法无损翻译带数字格式掩码的TO_NUMBER"
            );
        }
        return "toDecimal64("
                + toStr(columnList[0], assist, invokerList)
                + ",0)";
    }

    @Override
    protected String toString(FunctionStatement.ToDateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length == 1) {
            return "toDate("
                    + toStr(columnList[0], assist, invokerList)
                    + ")";
        }
        String pattern = clickHouseOracleDateFormat(
                columnList[1],
                "TO_DATE"
        );
        return "toDate(parseDateTime("
                + toStr(columnList[0], assist, invokerList)
                + "," + pattern + "))";
    }

    @Override
    protected String toString(FunctionStatement.ToTimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length == 1) {
            return "toDateTime("
                    + toStr(columnList[0], assist, invokerList)
                    + ")";
        }
        String pattern = clickHouseOracleDateFormat(
                columnList[1],
                "TO_TIMESTAMP"
        );
        return "parseDateTime("
                + toStr(columnList[0], assist, invokerList)
                + "," + pattern + ")";
    }

    private String clickHouseOracleDateFormat(
            Statement statement,
            String functionName
    ) throws AntlrException {
        if (!(statement instanceof SymbolStatement.StrStatement)) {
            throw new AntlrException(
                    "ClickHouse方言无法无损翻译动态" + functionName + "格式"
            );
        }
        String value = ((SymbolStatement.StrStatement) statement)
                .getValue()
                .toUpperCase()
                // 必须先替换最长标记，否则 YYYY 会先被 YY 拆坏，MONTH 也会被 MON 拆坏。
                .replace("YYYY", "%Y")
                .replace("YY", "%y")
                .replace("MONTH", "%M")
                .replace("MON", "%b")
                .replace("DAY", "%W")
                .replace("DY", "%a")
                .replace("MM", "%m")
                .replace("DD", "%d")
                .replace("HH24", "%H")
                .replace("HH", "%h")
                .replace("MI", "%i")
                .replace("SS", "%S")
                .replace("FF", "%f");
        return "'" + value.replace("'", "''") + "'";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.WeekExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toWeek(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.StrToDateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        String sourcePattern = literalDateFormat(columnList[1], "STR_TO_DATE");
        boolean hasDate = containsDate(sourcePattern);
        boolean hasTime = containsTime(sourcePattern);
        if (!hasDate && !hasTime) {
            throw new AntlrException(
                    "ClickHouse方言无法无损翻译STR_TO_DATE格式：" + sourcePattern
            );
        }
        String value = toStr(columnList[0], assist, invokerList);
        String pattern = toStr(columnList[1], assist, invokerList);
        if (hasDate && !hasTime) {
            return "toDate(parseDateTime(" + value + "," + pattern + "))";
        }
        if (!hasDate) {
            // ClickHouse 的 parseDateTime 必须包含日期部分，纯时间格式补一个固定的占位日期。
            String prefixedValue = "concat('1970-01-01 ',toString(" + value + "))";
            String prefixedPattern = "'%Y-%m-%d "
                    + pattern.substring(1);
            return "toTime(parseDateTime("
                    + prefixedValue + "," + prefixedPattern + "))";
        }
        return "parseDateTime(" + value + "," + pattern + ")";
    }

    private String literalDateFormat(Statement statement, String functionName)
            throws AntlrException {
        if (!(statement instanceof SymbolStatement.StrStatement)) {
            throw new AntlrException(
                    "ClickHouse方言无法无损翻译动态" + functionName + "格式"
            );
        }
        return ((SymbolStatement.StrStatement) statement).getSymbol();
    }

    private boolean containsDate(String pattern) {
        return pattern.contains("%Y")
                || pattern.contains("%y")
                || pattern.contains("%m")
                || pattern.contains("%c")
                || pattern.contains("%M")
                || pattern.contains("%b")
                || pattern.contains("%d")
                || pattern.contains("%e")
                || pattern.contains("%j");
    }

    private boolean containsTime(String pattern) {
        return pattern.contains("%H")
                || pattern.contains("%k")
                || pattern.contains("%h")
                || pattern.contains("%I")
                || pattern.contains("%l")
                || pattern.contains("%i")
                || pattern.contains("%S")
                || pattern.contains("%s")
                || pattern.contains("%T")
                || pattern.contains("%r")
                || pattern.contains("%f");
    }

    @Override
    protected String toString(IntervalStatement.YearIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement numStatement = statement.getStatement();
        String res = toStr(statement.getStatement(), assist, invokerList);
        if (numStatement instanceof SymbolStatement.StrStatement) {
            res = res.substring(1, res.length() - 1);
        }
        return "toIntervalYear(" + res + ")";
    }

    @Override
    protected String toString(IntervalStatement.QuarterIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement numStatement = statement.getStatement();
        String res = toStr(statement.getStatement(), assist, invokerList);
        if (numStatement instanceof SymbolStatement.StrStatement) {
            res = res.substring(1, res.length() - 1);
        }
        return "toIntervalQuarter(" + res + ")";
    }

    @Override
    protected String toString(IntervalStatement.MonthIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement numStatement = statement.getStatement();
        String res = toStr(statement.getStatement(), assist, invokerList);
        if (numStatement instanceof SymbolStatement.StrStatement) {
            res = res.substring(1, res.length() - 1);
        }
        return "toIntervalMonth(" + res + ")";
    }

    @Override
    protected String toString(IntervalStatement.WeekIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement numStatement = statement.getStatement();
        String res = toStr(statement.getStatement(), assist, invokerList);
        if (numStatement instanceof SymbolStatement.StrStatement) {
            res = res.substring(1, res.length() - 1);
        }
        return "toIntervalWeek(" + res + ")";
    }

    @Override
    protected String toString(IntervalStatement.DayIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement numStatement = statement.getStatement();
        String res = toStr(statement.getStatement(), assist, invokerList);
        if (numStatement instanceof SymbolStatement.StrStatement) {
            res = res.substring(1, res.length() - 1);
        }
        return "toIntervalDay(" + res + ")";
    }

    @Override
    protected String toString(IntervalStatement.HourIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement numStatement = statement.getStatement();
        String res = toStr(statement.getStatement(), assist, invokerList);
        if (numStatement instanceof SymbolStatement.StrStatement) {
            res = res.substring(1, res.length() - 1);
        }
        return "toIntervalHour(" + res + ")";
    }

    @Override
    protected String toString(IntervalStatement.MinuteIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement numStatement = statement.getStatement();
        String res = toStr(statement.getStatement(), assist, invokerList);
        if (numStatement instanceof SymbolStatement.StrStatement) {
            res = res.substring(1, res.length() - 1);
        }
        return "toIntervalMinute(" + res + ")";
    }

    @Override
    protected String toString(IntervalStatement.SecondIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement numStatement = statement.getStatement();
        String res = toStr(statement.getStatement(), assist, invokerList);
        if (numStatement instanceof SymbolStatement.StrStatement) {
            res = res.substring(1, res.length() - 1);
        }
        return "toIntervalSecond(" + res + ")";
    }

    @Override
    protected String toString(FunctionStatement.DateAddStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "plus(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.DateSubStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "minus(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(CastTypeStatement.SignedCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toInt64(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(CastTypeStatement.UnSignedCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toUInt64(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(CastTypeStatement.CharCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toString(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(CastTypeStatement.FloatCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toFloat32(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(CastTypeStatement.DoubleCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toFloat64(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(CastTypeStatement.DecimalCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement paramStatement = statement.getParamStatement();
        Statement decimalStatement = null;
        if (paramStatement instanceof BraceStatement) {
            BraceStatement braceStatement = (BraceStatement) paramStatement;
            Statement braceParamStatement = braceStatement.getStatement();
            if (braceParamStatement instanceof ListColumnStatement) {
                ListColumnStatement listColumnStatement = (ListColumnStatement) braceParamStatement;
                Statement[] columnList = listColumnStatement.getColumnList();
                if (columnList.length == 2) {
                    decimalStatement = columnList[1];
                }
            }
        }
        return "toDecimal64(" + toStr(statement.getStatement(), assist, invokerList) + "," + (decimalStatement == null ? "0" : toStr(decimalStatement, assist, invokerList)) + ")";
    }

    @Override
    protected String toString(CastTypeStatement.DateTimeCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toDateTime(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(CastTypeStatement.DateCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toDate(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(CastTypeStatement.TimeCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toTime(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.SignedConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toInt64(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.UnSignedConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toUInt64(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.CharConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toString(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.FloatConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toFloat32(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.DoubleConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toFloat64(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.DecimalConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement paramStatement = statement.getParamStatement();
        Statement decimalStatement = null;
        if (paramStatement != null && paramStatement instanceof BraceStatement) {
            BraceStatement braceStatement = (BraceStatement) paramStatement;
            Statement braceParamStatement = braceStatement.getStatement();
            if (braceParamStatement != null && braceParamStatement instanceof ListColumnStatement) {
                ListColumnStatement listColumnStatement = (ListColumnStatement) braceParamStatement;
                Statement[] columnList = listColumnStatement.getColumnList();
                if (columnList.length == 2) {
                    decimalStatement = columnList[1];
                }
            }
        }
        return "toDecimal64(" + toStr(statement.getStatement(), assist, invokerList) + "," + (decimalStatement == null ? "0" : toStr(decimalStatement, assist, invokerList)) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.DateTimeConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toDateTime(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.DateConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toDate(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.TimeConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toTime(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ConcatWsStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length == 0) {
            return "''";
        }
        if (columnList.length == 1) {
            return "if(isNull("
                    + toStr(columnList[0], assist, invokerList)
                    + "),NULL,'')";
        }
        StringBuilder builder = new StringBuilder("if(isNull(")
                .append(toStr(columnList[0], assist, invokerList))
                .append("),NULL,arrayStringConcat(arrayMap(x -> ifNull(x,''),")
                .append("arrayFilter(x -> isNotNull(x),[");
        for (int i = 1; i < columnList.length; i++) {
            if (i > 1) {
                builder.append(",");
            }
            builder.append("toString(")
                    .append(toStr(columnList[i], assist, invokerList))
                    .append(")");
        }
        builder.append("])),")
                .append("ifNull(")
                .append(toStr(columnList[0], assist, invokerList))
                .append(",'')")
                .append("))");
        return builder.toString();
    }

    @Override
    protected String toString(FunctionStatement.StrcmpStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return "CASE WHEN "
                + toStr(columnList[0], assist, invokerList)
                + " IS NULL OR "
                + toStr(columnList[1], assist, invokerList)
                + " IS NULL THEN NULL WHEN "
                + toStr(columnList[0], assist, invokerList)
                + "<"
                + toStr(columnList[1], assist, invokerList)
                + " THEN -1 WHEN "
                + toStr(columnList[0], assist, invokerList)
                + ">"
                + toStr(columnList[1], assist, invokerList)
                + " THEN 1 ELSE 0 END";
    }

    @Override
    protected String toString(FunctionStatement.LtrimStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "trimLeft(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.LeftStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return clickHouseLeftRight("leftUTF8", statement, assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.RightStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return clickHouseLeftRight("rightUTF8", statement, assist, invokerList);
    }

    /**
     * ClickHouse 的字符截取函数对负长度不等同于 MySQL，这里统一补齐 NULL 和非正长度语义。
     */
    private String clickHouseLeftRight(
            String function,
            FunctionStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return "CASE WHEN "
                + toStr(columnList[0], assist, invokerList)
                + " IS NULL OR "
                + toStr(columnList[1], assist, invokerList)
                + " IS NULL THEN NULL WHEN "
                + toStr(columnList[1], assist, invokerList)
                + "<=0 THEN '' ELSE "
                + function + "(toString("
                + toStr(columnList[0], assist, invokerList)
                + "),"
                + toStr(columnList[1], assist, invokerList)
                + ") END";
    }

    @Override
    protected String toString(FunctionStatement.ReverseStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "reverseUTF8(toString("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + "))";
    }

    @Override
    protected String toString(FunctionStatement.SubStrStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        StringBuilder builder = new StringBuilder("substringUTF8(toString(")
                .append(toStr(columnList[0], assist, invokerList))
                .append("),")
                .append(toStr(columnList[1], assist, invokerList));
        if (columnList.length > 2) {
            builder.append(",")
                    .append(toStr(columnList[2], assist, invokerList));
        }
        return builder.append(")").toString();
    }

    @Override
    protected String toString(FunctionStatement.RtrimStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "trimRight(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.TrimStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (statement.isSpecialSyntax()) {
            String function = "trimBoth";
            if ("LEADING".equals(statement.getMode())) {
                function = "trimLeft";
            } else if ("TRAILING".equals(statement.getMode())) {
                function = "trimRight";
            }
            StringBuilder builder = new StringBuilder(function)
                    .append('(')
                    .append(toStr(
                            statement.getSource(),
                            assist,
                            invokerList
                    ));
            if (statement.getRemoval() != null) {
                builder.append(',')
                        .append(toStr(
                                statement.getRemoval(),
                                assist,
                                invokerList
                        ));
            }
            return builder.append(')').toString();
        }
        return "trimBoth(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.SpaceStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "leftPadUTF8(' ',"
                + toStr(((ListColumnStatement) statement.getParamsStatement()).getColumnList()[0], assist, invokerList)
                + ",' ')";
    }

    @Override
    protected String toString(FunctionStatement.LpadStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return "leftPadUTF8(toString("
                + toStr(columnList[0], assist, invokerList)
                + "),"
                + toStr(columnList[1], assist, invokerList)
                + ",toString("
                + toStr(columnList[2], assist, invokerList)
                + "))";
    }

    @Override
    protected String toString(FunctionStatement.RpadStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return "rightPadUTF8(toString("
                + toStr(columnList[0], assist, invokerList)
                + "),"
                + toStr(columnList[1], assist, invokerList)
                + ",toString("
                + toStr(columnList[2], assist, invokerList)
                + "))";
    }

    @Override
    protected String toString(FunctionStatement.RandStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (((ListColumnStatement) statement.getParamsStatement()).getColumnList().length > 0) {
            throw new AntlrException(
                    "ClickHouse方言无法无损翻译带种子的RAND"
            );
        }
        return "randCanonical()";
    }

    @Override
    protected String toString(FunctionStatement.TruncateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "truncate(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.CurDateStatement statement, Assist assist, List<Invoker> invokerList) {
        return "today()";
    }

    @Override
    protected String toString(FunctionStatement.CurrentDateStatement statement, Assist assist, List<Invoker> invokerList) {
        return "today()";
    }

    @Override
    protected String toString(FunctionStatement.CurTimeStatement statement, Assist assist, List<Invoker> invokerList) {
        return "now()";
    }

    @Override
    protected String toString(FunctionStatement.CurrentTimeStatement statement, Assist assist, List<Invoker> invokerList) {
        return "now()";
    }

    @Override
    protected String toString(FunctionStatement.DateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toDate(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.TimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toDateTime(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.UnixTimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return columnList.length == 0
                ? "toUnixTimestamp(now())"
                : "toUnixTimestamp(" + toStr(columnList[0], assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.FromUnixTimeStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        String value = "fromUnixTimestamp("
                + toStr(columnList[0], assist, invokerList)
                + ")";
        if (columnList.length > 1) {
            String pattern = literalDateFormat(columnList[1], "FROM_UNIXTIME");
            return "formatDateTime(" + value + "," + pattern + ")";
        }
        return value;
    }

    @Override
    protected String toString(FunctionStatement.IsNullStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "isNull(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.DateDiffStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return "dateDiff('day',"
                + toStr(columnList[1], assist, invokerList)
                + ","
                + toStr(columnList[0], assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(FunctionStatement.DayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toDayOfMonth(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.DayOfWeekStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "(toDayOfWeek(" + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")%7)+1";
    }

    @Override
    protected String toString(FunctionStatement.WeekDayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toDayOfWeek(" + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")-1";
    }

    @Override
    protected String toString(FunctionStatement.DayOfYearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toDayOfYear(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.HourStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toHour(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.MinuteStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toMinute(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.LastDayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "minus(toStartOfMonth(plus(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",toIntervalMonth(1))),toIntervalDay(1))";
    }

    @Override
    protected String toString(FunctionStatement.MonthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toMonth(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.SysDateStatement statement, Assist assist, List<Invoker> invokerList) {
        return "now()";
    }

    @Override
    protected String toString(FunctionStatement.QuarterStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toQuarter(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.SecondStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toSecond(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.WeekOfYearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toISOWeek(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.YearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "toYear(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConditionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        OperStatement oper = statement.getOper();
        switch (oper.getNameId()) {
            case -236816094://LLMStatement
            {
                String left = toStr(statement.getLeft(), assist, invokerList);
                String right = toStr(statement.getRight(), assist, invokerList);
                return "bitShiftLeft(" + left + "," + right + ")";
            }
            case -1654093342://RRMStatement
            {
                String left = toStr(statement.getLeft(), assist, invokerList);
                String right = toStr(statement.getRight(), assist, invokerList);
                return "bitShiftRight(" + left + "," + right + ")";
            }
            case 105041637://BITANDStatement
                return "bitAnd(" + toStr(statement.getLeft(), assist, invokerList) + "," + toStr(statement.getRight(), assist, invokerList) + ")";
            case -233322561://BITORStatement
                return "bitOr(" + toStr(statement.getLeft(), assist, invokerList) + "," + toStr(statement.getRight(), assist, invokerList) + ")";
            case -1474196255://BITXORStatement
                return "bitXor(" + toStr(statement.getLeft(), assist, invokerList) + "," + toStr(statement.getRight(), assist, invokerList) + ")";
            default:
                return super.toString(statement, assist, invokerList);
        }
    }
}
