package com.dream.antlr.sql;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.*;
import com.dream.antlr.util.AntlrUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * PostgreSQL 方言。
 * 将 MySQL 标识符、分页、字符串、数值、日期时间、聚合和 JSON 语法改写为 PostgreSQL 等价表达式。
 */
public class ToPostgreSQL extends ToPubSQL {
    private final Map<String, String> replaceMap = new HashMap<>();

    public ToPostgreSQL() {
        replaceMap.put("%Y", "yyyy");
        replaceMap.put("%y", "yy");
        replaceMap.put("%c", "FMMM");
        replaceMap.put("%m", "mm");
        replaceMap.put("%d", "dd");
        replaceMap.put("%e", "FMDD");
        replaceMap.put("%H", "HH24");
        replaceMap.put("%k", "FMHH24");
        replaceMap.put("%h", "HH12");
        replaceMap.put("%I", "HH12");
        replaceMap.put("%l", "FMHH12");
        replaceMap.put("%i", "mi");
        replaceMap.put("%S", "SS");
        replaceMap.put("%s", "SS");
        replaceMap.put("%j", "ddd");
        replaceMap.put("%T", "HH24:MI:SS");
        replaceMap.put("%W", "FMDay");
        replaceMap.put("%a", "FMDy");
        replaceMap.put("%M", "FMMonth");
        replaceMap.put("%b", "FMMon");
        replaceMap.put("%p", "AM");
        replaceMap.put("%r", "HH12:MI:SS AM");
        replaceMap.put("%f", "US");
        replaceMap.put("%v", "iw");
    }

    @Override
    protected void checkWindowGroups() {
    }

    @Override
    protected void checkNamedWindows() {
    }

    @Override
    protected void checkForUpdateStatement(ForUpdateStatement statement) {
    }

    @Override
    protected void checkRecursiveWith() {
    }

    @Override
    protected void checkLateral() {
    }

    @Override
    protected void checkValuesTableConstructor() {
    }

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
        // PostgreSQL 的 STRING_AGG(DISTINCT ... ORDER BY ...) 对排序表达式有额外限制，
        // 无法确认与 MySQL 等价的组合必须拒绝。
        if (distinct && order != null) {
            throw new AntlrException(
                    "PostgreSQL方言无法无损翻译同时使用DISTINCT和ORDER BY不同表达式的GROUP_CONCAT"
            );
        }
        StringBuilder builder = new StringBuilder();
        if (distinct) {
            builder.append("DISTINCT ");
        }
        builder.append("CAST(")
                .append(toStr(statement.getParamsStatement(), assist, invokerList))
                .append(" AS TEXT)");
        if (separator != null) {
            builder.append("," + toStr(separator, assist, invokerList));
        } else {
            builder.append(",','");
        }
        if (order != null) {
            builder.append(" " + toStr(order, assist, invokerList));
        }
        return "STRING_AGG(" + builder + ")";
    }

    @Override
    protected String toString(FunctionStatement.ConcatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length == 0) {
            return "''";
        }
        // 拼接前统一转为文本，同时利用 PostgreSQL 中 || 遇 NULL 返回 NULL 的语义。
        StringBuilder builder = new StringBuilder();
        for (int i = 0; i < columnList.length; i++) {
            if (i > 0) {
                builder.append("||");
            }
            builder.append("CAST(")
                    .append(toStr(columnList[i], assist, invokerList))
                    .append(" AS TEXT)");
        }
        return builder.toString();
    }

    @Override
    protected String toString(FunctionStatement.FindInSetStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        ListColumnStatement listColumnStatement = (ListColumnStatement) statement.getParamsStatement();
        Statement[] columnList = listColumnStatement.getColumnList();
        // 用带边界参数的字符串匹配实现精确元素查找，并保持 NULL、空列表返回 0 的 MySQL 语义。
        return "CASE WHEN "
                + toStr(columnList[0], assist, invokerList)
                + " IS NULL OR "
                + toStr(columnList[1], assist, invokerList)
                + " IS NULL THEN NULL WHEN "
                + "CAST("
                + toStr(columnList[1], assist, invokerList)
                + " AS TEXT)='' THEN 0 ELSE COALESCE(ARRAY_POSITION("
                + "STRING_TO_ARRAY(CAST("
                + toStr(columnList[1], assist, invokerList)
                + " AS TEXT) , ','),CAST("
                + toStr(columnList[0], assist, invokerList)
                + " AS TEXT)),0) END";
    }

    @Override
    protected String toString(FunctionStatement.LcaseStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LOWER(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.UcaseStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "UPPER(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.RepeatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "REPEAT(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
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
    protected String toString(FunctionStatement.LeftStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return pgLeftRight("LEFT", statement, assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.RightStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return pgLeftRight("RIGHT", statement, assist, invokerList);
    }

    /**
     * PostgreSQL 的 LEFT/RIGHT 对负长度会报错，而 MySQL 返回空字符串，因此显式补齐边界。
     */
    private String pgLeftRight(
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
                + function + "(CAST("
                + toStr(columnList[0], assist, invokerList)
                + " AS TEXT),"
                + toStr(columnList[1], assist, invokerList)
                + ") END";
    }

    @Override
    protected String toString(FunctionStatement.SubStrStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        boolean hasLength = columnList.length > 2;
        Integer literalStart = integerLiteral(columnList[1]);
        Integer literalLength = hasLength ? integerLiteral(columnList[2]) : null;
        // 常见正数位置直接使用 SUBSTR；动态位置和零、负位置才生成兼容 MySQL 的分支表达式。
        if (literalStart != null && literalStart > 0
                && (!hasLength
                || (literalLength != null && literalLength > 0))) {
            StringBuilder builder = new StringBuilder("SUBSTR(CAST(")
                    .append(toStr(columnList[0], assist, invokerList))
                    .append(" AS TEXT),")
                    .append(literalStart);
            if (hasLength) {
                builder.append(",")
                        .append(toStr(columnList[2], assist, invokerList));
            }
            return builder.append(")").toString();
        }
        StringBuilder builder = new StringBuilder("CASE WHEN ")
                .append(toStr(columnList[1], assist, invokerList))
                .append(" IS NULL OR ")
                .append(toStr(columnList[0], assist, invokerList))
                .append(" IS NULL");
        if (hasLength) {
            builder.append(" OR ")
                    .append(toStr(columnList[2], assist, invokerList))
                    .append(" IS NULL");
        }
        builder.append(" THEN NULL WHEN ")
                .append(toStr(columnList[1], assist, invokerList))
                .append("=0");
        if (hasLength) {
            builder.append(" OR ")
                    .append(toStr(columnList[2], assist, invokerList))
                    .append("<=0");
        }
        builder.append(" THEN '' WHEN ")
                .append(toStr(columnList[1], assist, invokerList))
                .append(">0 THEN SUBSTR(CAST(")
                .append(toStr(columnList[0], assist, invokerList))
                .append(" AS TEXT),")
                .append(toStr(columnList[1], assist, invokerList));
        if (hasLength) {
            builder.append(",")
                    .append(toStr(columnList[2], assist, invokerList));
        }
        builder.append(") WHEN -(")
                .append(toStr(columnList[1], assist, invokerList))
                .append(")<=")
                .append(pgCharLength(columnList[0], assist, invokerList))
                .append(" THEN ");
        if (hasLength) {
            builder.append("LEFT(");
        }
        builder.append("RIGHT(CAST(")
                .append(toStr(columnList[0], assist, invokerList))
                .append(" AS TEXT),-(")
                .append(toStr(columnList[1], assist, invokerList))
                .append("))");
        if (hasLength) {
            builder.append(",")
                    .append(toStr(columnList[2], assist, invokerList))
                    .append(")");
        }
        return builder.append(" ELSE '' END").toString();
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

    private String pgCharLength(
            Statement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return "LENGTH(CAST("
                + toStr(statement, assist, invokerList)
                + " AS TEXT))";
    }

    @Override
    protected String toString(FunctionStatement.InStrStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "STRPOS(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.LocateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length == 2) {
            return "STRPOS(" + toStr(columnList[1], assist, invokerList) + "," + toStr(columnList[0], assist, invokerList) + ")";
        } else {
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
                        + "<=0 THEN 0 ELSE CASE "
                        + locateExpression(columnList, assist, invokerList)
                        + "+"
                        + toStr(columnList[2], assist, invokerList)
                        + " WHEN "
                        + toStr(columnList[2], assist, invokerList)
                        + " THEN 0 ELSE "
                        + locateExpression(columnList, assist, invokerList)
                        + "+"
                        + toStr(columnList[2], assist, invokerList)
                        + "-1 END END";
            }
            String search = locateExpression(columnList, assist, invokerList);
            return "CASE " + search + "+"
                    + toStr(columnList[2], assist, invokerList)
                    + " WHEN "
                    + toStr(columnList[2], assist, invokerList)
                    + " THEN 0 ELSE "
                    + locateExpression(columnList, assist, invokerList)
                    + "+"
                    + toStr(columnList[2], assist, invokerList)
                    + "-1 END";
        }
    }

    private String locateExpression(
            Statement[] columnList,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        // LOCATE(substr,str,pos) 从 pos 开始计数，需要把相对位置换算回原字符串位置。
        return "STRPOS(SUBSTRING("
                + toStr(columnList[1], assist, invokerList)
                + ","
                + toStr(columnList[2], assist, invokerList)
                + "),"
                + toStr(columnList[0], assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(FunctionStatement.DateForMatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        validateDateFormat(columnList[1]);
        String pattern = AntlrUtil.replace(toStr(columnList[1], assist, invokerList), replaceMap);
        return "TO_CHAR(" + toStr(columnList[0], assist, invokerList) + "," + pattern + ")";
    }

    @Override
    protected String toString(FunctionStatement.StrToDateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        validateDateFormat(columnList[1]);
        String pattern = AntlrUtil.replace(toStr(columnList[1], assist, invokerList), replaceMap);
        String value = toStr(columnList[0], assist, invokerList);
        // 只有日期的格式使用 TO_DATE，避免 TO_TIMESTAMP 额外补出时间部分。
        if (columnList[1] instanceof SymbolStatement.StrStatement
                && !containsTime(formatPattern(columnList[1]))) {
            return "TO_DATE(" + value + "," + pattern + ")";
        }
        return "TO_TIMESTAMP(" + value + "," + pattern + ")::TIMESTAMP";
    }

    private String formatPattern(Statement statement) throws AntlrException {
        if (!(statement instanceof SymbolStatement.StrStatement)) {
            throw new AntlrException(
                    "PostgreSQL方言无法无损翻译动态日期格式"
            );
        }
        return ((SymbolStatement.StrStatement) statement).getValue();
    }

    private void validateDateFormat(Statement statement) throws AntlrException {
        String pattern = formatPattern(statement);
        for (int i = 0; i < pattern.length(); i++) {
            if (pattern.charAt(i) != '%') {
                continue;
            }
            if (i + 1 >= pattern.length()) {
                throw new AntlrException(
                        "PostgreSQL方言无法无损翻译日期格式：" + pattern
                );
            }
            char directive = pattern.charAt(++i);
            if (directive != '%' && !replaceMap.containsKey("%" + directive)) {
                throw new AntlrException(
                        "PostgreSQL方言无法无损翻译日期格式：" + pattern
                );
            }
        }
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
    protected String toString(CastTypeStatement.SignedCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS BIGINT)";
    }

    @Override
    protected String toString(CastTypeStatement.UnSignedCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS BIGINT)";
    }

    @Override
    protected String toString(CastTypeStatement.DoubleCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS DOUBLE PRECISION)";
    }

    @Override
    protected String toString(CastTypeStatement.FloatCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS REAL)";
    }

    @Override
    protected String toString(CastTypeStatement.DateTimeCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS TIMESTAMP)";
    }

    @Override
    protected String toString(ConvertTypeStatement.DateConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS DATE)";
    }

    @Override
    protected String toString(ConvertTypeStatement.TimeConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS TIME)";
    }

    @Override
    protected String toString(ConvertTypeStatement.DateTimeConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS TIMESTAMP)";
    }

    @Override
    protected String toString(ConvertTypeStatement.DecimalConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList)
                + " AS DECIMAL" + toStr(statement.getParamStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.SignedConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS BIGINT)";
    }

    @Override
    protected String toString(ConvertTypeStatement.UnSignedConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS BIGINT)";
    }

    @Override
    protected String toString(ConvertTypeStatement.FloatConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS REAL)";
    }

    @Override
    protected String toString(ConvertTypeStatement.DoubleConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS DOUBLE PRECISION)";
    }

    @Override
    protected String toString(ConvertTypeStatement.CharConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS VARCHAR)";
    }

    @Override
    protected String toString(CastTypeStatement.CharCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS VARCHAR)";
    }

    @Override
    protected String toString(FunctionStatement.CharLengthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LENGTH(CAST("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + " AS TEXT))";
    }

    @Override
    protected String toString(FunctionStatement.LengthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "OCTET_LENGTH(CAST("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + " AS TEXT))";
    }

    @Override
    protected String toString(FunctionStatement.RpadStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "RPAD(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.LogStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (((ListColumnStatement) statement.getParamsStatement()).getColumnList().length == 1) {
            return "LN(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
        } else {
            return "LOG(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
        }
    }

    @Override
    protected String toString(FunctionStatement.Log2Statement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LOG(2," + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.Log10Statement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LOG(10," + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.RandStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (((ListColumnStatement) statement.getParamsStatement()).getColumnList().length > 0) {
            throw new AntlrException(
                    "PostgreSQL方言无法无损翻译带种子的RAND"
            );
        }
        return "RANDOM()";
    }

    @Override
    protected String toString(FunctionStatement.TruncateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        // 通过 SIGN、ABS 和 FLOOR 组合实现 MySQL 的向零截断，避免 PostgreSQL TRUNC 的边界差异。
        return "SIGN("
                + toStr(columnList[0], assist, invokerList)
                + ")*FLOOR(ABS("
                + toStr(columnList[0], assist, invokerList)
                + ")*POWER(10,"
                + "("
                + toStr(columnList[1], assist, invokerList)
                + ")))*POWER(10,-("
                + toStr(columnList[1], assist, invokerList)
                + "))";
    }

    @Override
    protected String toString(FunctionStatement.TimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getParamsStatement(), assist, invokerList) + " AS TIMESTAMP)";
    }

    @Override
    protected String toString(IntervalStatement.YearIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return intervalExpression(statement.getStatement(), "YEAR", 1, assist, invokerList);
    }

    @Override
    protected String toString(IntervalStatement.QuarterIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return intervalExpression(statement.getStatement(), "MONTH", 3, assist, invokerList);
    }

    @Override
    protected String toString(IntervalStatement.MonthIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return intervalExpression(statement.getStatement(), "MONTH", 1, assist, invokerList);
    }

    @Override
    protected String toString(IntervalStatement.WeekIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return intervalExpression(statement.getStatement(), "WEEK", 1, assist, invokerList);
    }

    @Override
    protected String toString(IntervalStatement.DayIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return intervalExpression(statement.getStatement(), "DAY", 1, assist, invokerList);
    }

    @Override
    protected String toString(IntervalStatement.HourIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return intervalExpression(statement.getStatement(), "HOUR", 1, assist, invokerList);
    }

    @Override
    protected String toString(IntervalStatement.MinuteIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return intervalExpression(statement.getStatement(), "MINUTE", 1, assist, invokerList);
    }

    @Override
    protected String toString(IntervalStatement.SecondIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return intervalExpression(statement.getStatement(), "SECOND", 1, assist, invokerList);
    }

    /**
     * 字面量可直接写成 PostgreSQL INTERVAL；动态数量需要显式乘法表达式。
     */
    private String intervalExpression(
            Statement numStatement,
            String unit,
            int multiplier,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        String value = toStr(numStatement, assist, invokerList);
        boolean literal = numStatement instanceof SymbolStatement.StrStatement
                || numStatement instanceof SymbolStatement.NumberStatement;
        if (!literal) {
            String factor = multiplier == 1
                    ? value
                    : "(" + value + "*" + multiplier + ")";
            return "(" + factor + " * INTERVAL '1 " + unit + "')";
        }
        if (numStatement instanceof SymbolStatement.StrStatement) {
            value = value.substring(1, value.length() - 1);
        }
        if (multiplier != 1) {
            value = String.valueOf(Integer.parseInt(value) * multiplier);
        }
        return "INTERVAL '" + value + " " + unit + "'";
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
            if (statement.getSecond() != null) {
                builder.append("LIMIT " + toStr(statement.getSecond(), assist, invokerList));
                builder.append(" OFFSET " + toStr(statement.getFirst(), assist, invokerList));
            } else {
                builder.append("LIMIT " + toStr(statement.getFirst(), assist, invokerList));
            }
        }
        return builder.toString();
    }

    @Override
    protected String toString(FunctionStatement.UnixTimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        String value = columns.length == 0
                ? "CURRENT_TIMESTAMP"
                : toStr(columns[0], assist, invokerList);
        return "EXTRACT(epoch FROM " + value + ")::INTEGER";
    }

    @Override
    protected String toString(FunctionStatement.DateAddStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        ListColumnStatement paramsStatement = (ListColumnStatement) statement.getParamsStatement();
        Statement[] columnList = paramsStatement.getColumnList();
        return toStr(columnList[0], assist, invokerList) + "+" + toStr(columnList[1], assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.DateSubStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        ListColumnStatement paramsStatement = (ListColumnStatement) statement.getParamsStatement();
        Statement[] columnList = paramsStatement.getColumnList();
        return toStr(columnList[0], assist, invokerList) + "-" + toStr(columnList[1], assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.CurDateStatement statement, Assist assist, List<Invoker> invokerList) {
        return "CURRENT_DATE";
    }

    @Override
    protected String toString(FunctionStatement.CurrentDateStatement statement, Assist assist, List<Invoker> invokerList) {
        return "CURRENT_DATE";
    }

    @Override
    protected String toString(FunctionStatement.CurTimeStatement statement, Assist assist, List<Invoker> invokerList) {
        return "LOCALTIME";
    }

    @Override
    protected String toString(FunctionStatement.CurrentTimeStatement statement, Assist assist, List<Invoker> invokerList) {
        return "LOCALTIME";
    }

    @Override
    protected String toString(FunctionStatement.SysDateStatement statement, Assist assist, List<Invoker> invokerList) {
        return "CLOCK_TIMESTAMP()";
    }

    @Override
    protected String toString(FunctionStatement.DateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getParamsStatement(), assist, invokerList) + " AS DATE)";
    }

    @Override
    protected String toString(FunctionStatement.FromUnixTimeStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        String timestamp = "TO_TIMESTAMP("
                + toStr(columns[0], assist, invokerList)
                + ")::TIMESTAMP";
        if (columns.length > 1) {
            validateDateFormat(columns[1]);
            String pattern = AntlrUtil.replace(
                    toStr(columns[1], assist, invokerList),
                    replaceMap
            );
            return "TO_CHAR(" + timestamp + "," + pattern + ")";
        }
        return timestamp;
    }

    @Override
    protected String toString(FunctionStatement.DateDiffStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return "CAST("
                + toStr(columnList[0], assist, invokerList)
                + " AS DATE)-CAST("
                + toStr(columnList[1], assist, invokerList)
                + " AS DATE)";
    }

    @Override
    protected String toString(FunctionStatement.DayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST((TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'dd')) AS INTEGER)";
    }

    @Override
    protected String toString(FunctionStatement.DayOfWeekStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST((TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'d')) AS INTEGER)";
    }

    @Override
    protected String toString(FunctionStatement.WeekDayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "EXTRACT(ISODOW FROM " + toStr(statement.getParamsStatement(), assist, invokerList) + ")-1";
    }

    @Override
    protected String toString(FunctionStatement.DayOfYearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'ddd') AS INTEGER)";
    }

    @Override
    protected String toString(FunctionStatement.HourStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST((TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'hh24'))AS INTEGER)";
    }

    @Override
    protected String toString(FunctionStatement.MinuteStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST((TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'mi')) AS INTEGER)";
    }

    @Override
    protected String toString(FunctionStatement.LastDayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "(DATE_TRUNC('month', " + toStr(statement.getParamsStatement(), assist, invokerList) + ") + INTERVAL '1 month - 1 day')::date";
    }

    @Override
    protected String toString(FunctionStatement.MonthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST((TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'mm')) AS INTEGER)";
    }


    @Override
    protected String toString(FunctionStatement.QuarterStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST((TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'q')) AS INTEGER)";
    }

    @Override
    protected String toString(FunctionStatement.SecondStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST((TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'ss')) AS INTEGER)";
    }

    @Override
    protected String toString(FunctionStatement.WeekOfYearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST((TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'IW'" + ")) AS INTEGER)";
    }

    @Override
    protected String toString(FunctionStatement.YearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST((TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'yyyy'" + ")) AS INTEGER)";
    }

    @Override
    protected String toString(FunctionStatement.IsNullStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CASE WHEN "
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + " IS NULL THEN 1 ELSE 0 END";
    }

    @Override
    protected String toString(FunctionStatement.IfNullStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "COALESCE(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.IfStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        String condition;
        if (columnList[0] instanceof ConditionStatement) {
            condition = toStr(columnList[0], assist, invokerList);
        } else {
            condition = "SIGN(" + toStr(columnList[0], assist, invokerList) + ")<>0";
        }
        return "CASE WHEN " + condition + " THEN " + toStr(columnList[1], assist, invokerList) + " ELSE " + toStr(columnList[2], assist, invokerList) + " END";
    }

    @Override
    protected String toString(FunctionStatement.SpaceStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "REPEAT(' ',"
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(FunctionStatement.ToCharStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length == 1) {
            return "CAST(" + toStr(columnList[0], assist, invokerList) + " AS VARCHAR)";
        } else {
            return "TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
        }
    }

    @Override
    protected String toString(FunctionStatement.ToNumberStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length == 1) {
            return "CAST(" + toStr(columnList[0], assist, invokerList) + " AS DECIMAL)";
        } else {
            return "TO_NUMBER(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
        }
    }

    @Override
    protected String toString(OperStatement.BITXORStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "#";
    }

    @Override
    protected String toString(OperStatement.NullSafeEqStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return " IS NOT DISTINCT FROM ";
    }

    @Override
    protected String toString(FunctionStatement.JsonObjectStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "JSON_BUILD_OBJECT(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.JsonArrayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "JSON_BUILD_ARRAY(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.JsonArrayAggStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "JSON_AGG(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(GroupStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (statement.isRollup()) {
            return "GROUP BY ROLLUP("
                    + toStr(statement.getGroup(), assist, invokerList)
                    + ")";
        }
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(ValuesRowStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return toStr(statement.getValues(), assist, invokerList);
    }

    /*
     * DDL 支持范围以 PostgreSQL 10+ 为基线：标准建表/删表、索引、重命名和
     * 列类型修改中无法通过一条等价语句表达的部分会明确拒绝。
     */
    @Override
    protected boolean ddlStandardSupported() {
        return true;
    }

    @Override
    protected boolean ddlSupportsIfNotExists() {
        return true;
    }

    @Override
    protected boolean ddlSupportsCreateDatabaseIfNotExists() {
        return false;
    }

    @Override
    protected boolean ddlSupportsIfExists() {
        return true;
    }

    @Override
    protected boolean ddlSupportsDropIndexIfExists() {
        return true;
    }

    @Override
    protected boolean ddlSupportsCascade() {
        return true;
    }

    @Override
    protected boolean ddlSupportsCreateIndexIfNotExists() {
        return true;
    }

    @Override
    protected boolean ddlSupportsCreateView() {
        return true;
    }

    @Override
    protected boolean ddlSupportsAlterView() {
        return true;
    }

    @Override
    protected boolean ddlSupportsReplaceView() {
        return true;
    }

    @Override
    protected boolean ddlSupportsViewCheckOption() {
        return true;
    }

    @Override
    protected boolean ddlSupportsDropView() {
        return true;
    }

    @Override
    protected boolean ddlSupportsMultipleDropViews() {
        return true;
    }

    @Override
    protected boolean ddlSupportsDropViewCascade() {
        return true;
    }

    @Override
    protected String ddlViewAlterPrefix() {
        return "CREATE OR REPLACE VIEW ";
    }

    @Override
    protected boolean ddlSupportsCreateTableLike() {
        return true;
    }

    @Override
    protected String ddlCreateTableLikeSuffix(
            Statement sourceTable,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return " (LIKE "
                + toStr(sourceTable, assist, invokerList)
                + " INCLUDING ALL)";
    }

    @Override
    protected boolean ddlDropIndexUsesOnTable() {
        return false;
    }

    @Override
    protected boolean ddlSupportsIndexExpression() {
        return true;
    }

    @Override
    protected boolean ddlSupportsTemporaryCreateTable() {
        return true;
    }

    @Override
    protected boolean ddlSupportsTemporaryDropTable() {
        return false;
    }

    @Override
    protected boolean ddlSupportsRenameColumn() {
        return true;
    }

    @Override
    protected boolean ddlSupportsRenameTable() {
        return true;
    }

    @Override
    protected boolean ddlSupportsMultipleDropTables() {
        return true;
    }

    @Override
    protected boolean ddlSupportsDatabaseDdl() {
        return true;
    }

    @Override
    protected boolean ddlSupportsTruncate() {
        return true;
    }

    @Override
    protected boolean ddlSupportsModifyColumn() {
        return true;
    }

    @Override
    protected boolean ddlSupportsChangeColumn() {
        return false;
    }

    @Override
    protected boolean ddlSupportsAlterColumnDefault() {
        return true;
    }

    @Override
    protected boolean ddlSupportsRenameIndex() {
        return true;
    }

    @Override
    protected boolean ddlSupportsAlterDropIndex() {
        return false;
    }

    @Override
    protected boolean ddlSupportsDropPrimaryKey() {
        return false;
    }

    @Override
    protected boolean ddlSupportsDropForeignKey() {
        return true;
    }

    @Override
    protected boolean ddlDropForeignKeyAsConstraint() {
        return true;
    }

    @Override
    protected boolean ddlSupportsMultipleAlterActions() {
        return true;
    }

    @Override
    protected String ddlAlterActionSeparator() {
        return ",";
    }

    @Override
    protected String renderAlterTable(
            DdlStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        boolean hasRenameIndex = containsAlterAction(
                statement,
                DdlStatement.AlterAction.Type.RENAME_INDEX
        );
        if (hasRenameIndex) {
            if (statement.getAlterActions().size() != 1) {
                throw ddlUnsupported("ALTER INDEX与其它ALTER TABLE动作混用");
            }
            DdlStatement.AlterAction action =
                    statement.getAlterActions().get(0);
            if (!(action.getNewName() instanceof SymbolStatement)) {
                throw ddlUnsupported("带模式的索引新名称");
            }
            return "ALTER INDEX "
                    + toStr(action.getName(), assist, invokerList)
                    + " RENAME TO "
                    + toStr(action.getNewName(), assist, invokerList);
        }
        return super.renderAlterTable(statement, assist, invokerList);
    }

    private boolean containsAlterAction(
            DdlStatement statement,
            DdlStatement.AlterAction.Type type
    ) {
        for (DdlStatement.AlterAction action
                : statement.getAlterActions()) {
            if (action.getType() == type) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected String renderModifyColumn(
            DdlStatement.AlterAction action,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (action.getPosition() != null) {
            throw ddlUnsupported("ALTER TABLE列位置");
        }
        return renderPostgresColumnAlter(
                action.getColumn(),
                toStr(action.getColumn().getName(), assist, invokerList),
                assist,
                invokerList
        );
    }

    /**
     * 将 MySQL 的整体列定义改写为 PostgreSQL 的 ALTER COLUMN 动作。
     */
    private String renderPostgresColumnAlter(
            DdlStatement.ColumnDefinition column,
            String columnName,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        boolean notNull = false;
        DdlStatement.ColumnModifier defaultValue = null;
        for (DdlStatement.ColumnModifier modifier : column.getModifiers()) {
            switch (modifier.getType()) {
                case NOT_NULL:
                    notNull = true;
                    break;
                case NULL:
                    notNull = false;
                    break;
                case DEFAULT:
                    defaultValue = modifier;
                    break;
                default:
                    throw ddlUnsupported(
                            "PostgreSQL MODIFY/CHANGE列修饰"
                                    + modifier.getType()
                    );
            }
        }
        StringBuilder builder = new StringBuilder(
                "ALTER COLUMN " + columnName + " TYPE "
        ).append(renderDdlType(column.getTypeDefinition()));
        builder.append(",ALTER COLUMN ")
                .append(columnName)
                .append(notNull ? " SET NOT NULL" : " DROP NOT NULL");
        builder.append(",ALTER COLUMN ").append(columnName);
        if (defaultValue == null) {
            builder.append(" DROP DEFAULT");
        } else {
            builder.append(" SET DEFAULT ")
                    .append(toStr(
                            defaultValue.getExpression(),
                            assist,
                            invokerList
                    ));
        }
        return builder.toString();
    }

    @Override
    protected String ddlTypeName(String typeName) throws AntlrException {
        switch (typeName.toUpperCase(Locale.ROOT)) {
            case "TINYINT":
                return "SMALLINT";
            case "MEDIUMINT":
                return "INTEGER";
            case "INT":
            case "INTEGER":
                return "INTEGER";
            case "DOUBLE":
                return "DOUBLE PRECISION";
            case "DATETIME":
                return "TIMESTAMP";
            case "YEAR":
                return "SMALLINT";
            case "BINARY":
            case "VARBINARY":
            case "TINYBLOB":
            case "BLOB":
            case "MEDIUMBLOB":
            case "LONGBLOB":
                return "BYTEA";
            case "TINYTEXT":
            case "MEDIUMTEXT":
            case "LONGTEXT":
                return "TEXT";
            case "ENUM":
            case "SET":
                throw ddlUnsupported("列类型" + typeName);
            default:
                return typeName;
        }
    }

    @Override
    protected String ddlTypeSuffix(String typeName, String suffix) {
        switch (typeName.toUpperCase(Locale.ROOT)) {
            case "TINYINT":
            case "MEDIUMINT":
            case "INT":
            case "INTEGER":
            case "SMALLINT":
            case "BIGINT":
            case "DOUBLE":
            case "YEAR":
            case "BINARY":
            case "VARBINARY":
            case "TINYBLOB":
            case "BLOB":
            case "MEDIUMBLOB":
            case "LONGBLOB":
            case "TINYTEXT":
            case "TEXT":
            case "MEDIUMTEXT":
            case "LONGTEXT":
                return "";
            default:
                return suffix;
        }
    }

    @Override
    protected String ddlAutoIncrementClause() {
        return " GENERATED BY DEFAULT AS IDENTITY";
    }

    @Override
    protected String renderDdlGeneratedColumnModifier(
            DdlStatement.ColumnModifier modifier,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (!"STORED".equals(modifier.getStorage())) {
            throw ddlUnsupported(
                    "PostgreSQL 10-17基线中的非STORED生成列"
            );
        }
        return " GENERATED ALWAYS AS "
                + toStr(modifier.getExpression(), assist, invokerList)
                + " STORED";
    }

    @Override
    protected boolean ddlAutoIncrementBeforeModifiers() {
        return true;
    }
}
