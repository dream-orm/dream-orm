package com.dream.antlr.sql;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.*;
import com.dream.antlr.util.AntlrUtil;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * SQL Server 2012+ 方言。
 * 使用 OFFSET/FETCH 分页，并对 SQL Server 版本相关函数通过能力开关做显式校验。
 */
public class ToSQLServer extends ToPubSQL {
    private final Map<String, String> dateFormatMap = new HashMap<>();
    private final Map<String, String> oracleDateFormatMap = new HashMap<>();

    public ToSQLServer() {
        dateFormatMap.put("%Y", "yyyy");
        dateFormatMap.put("%y", "yy");
        dateFormatMap.put("%m", "MM");
        dateFormatMap.put("%c", "M");
        dateFormatMap.put("%d", "dd");
        dateFormatMap.put("%e", "d");
        dateFormatMap.put("%H", "HH");
        dateFormatMap.put("%k", "H");
        dateFormatMap.put("%h", "hh");
        dateFormatMap.put("%I", "hh");
        dateFormatMap.put("%l", "h");
        dateFormatMap.put("%i", "mm");
        dateFormatMap.put("%S", "ss");
        dateFormatMap.put("%s", "ss");
        dateFormatMap.put("%f", "ffffff");
        dateFormatMap.put("%p", "tt");
        dateFormatMap.put("%M", "MMMM");
        dateFormatMap.put("%b", "MMM");
        dateFormatMap.put("%W", "dddd");
        dateFormatMap.put("%a", "ddd");
        dateFormatMap.put("%T", "HH:mm:ss");
        dateFormatMap.put("%r", "hh:mm:ss tt");

        oracleDateFormatMap.put("YYYY", "yyyy");
        oracleDateFormatMap.put("yyyy", "yyyy");
        oracleDateFormatMap.put("YY", "yy");
        oracleDateFormatMap.put("yy", "yy");
        oracleDateFormatMap.put("MONTH", "MMMM");
        oracleDateFormatMap.put("Month", "MMMM");
        oracleDateFormatMap.put("month", "MMMM");
        oracleDateFormatMap.put("MON", "MMM");
        oracleDateFormatMap.put("Mon", "MMM");
        oracleDateFormatMap.put("mon", "MMM");
        oracleDateFormatMap.put("DAY", "dddd");
        oracleDateFormatMap.put("Day", "dddd");
        oracleDateFormatMap.put("day", "dddd");
        oracleDateFormatMap.put("DY", "ddd");
        oracleDateFormatMap.put("Dy", "ddd");
        oracleDateFormatMap.put("dy", "ddd");
        oracleDateFormatMap.put("MM", "MM");
        oracleDateFormatMap.put("mm", "MM");
        oracleDateFormatMap.put("DD", "dd");
        oracleDateFormatMap.put("dd", "dd");
        oracleDateFormatMap.put("HH24", "HH");
        oracleDateFormatMap.put("hh24", "HH");
        oracleDateFormatMap.put("HH", "hh");
        oracleDateFormatMap.put("hh", "hh");
        oracleDateFormatMap.put("MI", "mm");
        oracleDateFormatMap.put("mi", "mm");
        oracleDateFormatMap.put("SS", "ss");
        oracleDateFormatMap.put("ss", "ss");
    }

    protected boolean supportsStringAgg() {
        return true;
    }

    protected boolean supportsFormatFunction() {
        return true;
    }

    protected boolean supportsConcatWs() {
        return true;
    }

    @Override
    protected String toString(QueryStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        LimitStatement limitStatement = statement.getLimitStatement();
        if (limitStatement != null) {
            OrderStatement orderStatement = statement.getOrderStatement();
            if (orderStatement == null) {
                orderStatement = new OrderStatement();
                orderStatement.setStatement(new SymbolStatement.LetterStatement("(select 0)"));
                statement.setOrderStatement(orderStatement);
            }
        }
        return super.toString(statement, assist, invokerList);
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
        if (!supportsStringAgg()) {
            throw new AntlrException(
                    getName() + "方言不支持STRING_AGG，无法无损翻译GROUP_CONCAT"
            );
        }
        if (statement.isDistinct()) {
            throw new AntlrException(
                    "SQL Server方言无法无损翻译GROUP_CONCAT(DISTINCT ...)，"
                            + "该语法需要SQL Server 2022且当前方言基线不保证支持"
            );
        }
        Statement order = statement.getOrder();
        Statement separator = statement.getSeparator();
        StringBuilder builder = new StringBuilder();
        builder.append(toStr(statement.getParamsStatement(), assist, invokerList));
        if (separator != null) {
            builder.append("," + toStr(separator, assist, invokerList));
        } else {
            builder.append(",','");
        }
        String sql = "STRING_AGG(" + builder + ")";
        if (order != null) {
            sql += " WITHIN GROUP(" + toStr(order, assist, invokerList) + ")";
        }
        return sql;
    }

    @Override
    protected String toString(FunctionStatement.ConcatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length == 0) {
            return "''";
        }
        // SQL Server CONCAT 会跳过 NULL，MySQL CONCAT 遇 NULL 返回 NULL，需要先做整体判断。
        StringBuilder condition = new StringBuilder();
        for (int i = 0; i < columnList.length; i++) {
            if (i > 0) {
                condition.append(" OR ");
            }
            condition.append(toStr(columnList[i], assist, invokerList))
                    .append(" IS NULL");
        }
        if (columnList.length == 1) {
            return "CASE WHEN " + condition + " THEN NULL ELSE CONVERT(NVARCHAR(MAX),"
                    + toStr(columnList[0], assist, invokerList) + ") END";
        }
        StringBuilder values = new StringBuilder();
        for (int i = 0; i < columnList.length; i++) {
            if (i > 0) {
                values.append(",");
            }
            values.append(toStr(columnList[i], assist, invokerList));
        }
        return "CASE WHEN " + condition + " THEN NULL ELSE CONCAT("
                + values + ") END";
    }

    @Override
    protected String toString(FunctionStatement.ConcatWsStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (!supportsConcatWs()) {
            throw new AntlrException(
                    getName() + "方言不支持CONCAT_WS，需要SQL Server 2017或更高版本"
            );
        }
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length == 0) {
            return "''";
        }
        if (columnList.length == 1) {
            return "CASE WHEN "
                    + toStr(columnList[0], assist, invokerList)
                    + " IS NULL THEN NULL ELSE '' END";
        }
        return super.toString(statement, assist, invokerList);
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
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return "CASE WHEN "
                + toStr(columnList[0], assist, invokerList)
                + " IS NULL OR "
                + toStr(columnList[1], assist, invokerList)
                + " IS NULL THEN NULL WHEN "
                + toStr(columnList[1], assist, invokerList)
                + "<=0 THEN '' ELSE REPLICATE(CONVERT(NVARCHAR(MAX),"
                + toStr(columnList[0], assist, invokerList)
                + "),"
                + toStr(columnList[1], assist, invokerList)
                + ") END";
    }

    @Override
    protected String toString(FunctionStatement.SpaceStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        String length = toStr(statement.getParamsStatement(), assist, invokerList);
        return "CASE WHEN " + length + "<=0 THEN '' ELSE SPACE("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ") END";
    }

    @Override
    protected String toString(FunctionStatement.InStrStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return "CHARINDEX(" + toStr(columnList[1], assist, invokerList) + "," + toStr(columnList[0], assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.FindInSetStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        // 在列表两端补逗号后匹配，避免把子串误判为完整元素；元素数由前缀中的逗号决定。
        return "CASE WHEN "
                + toStr(columnList[0], assist, invokerList)
                + " IS NULL OR "
                + toStr(columnList[1], assist, invokerList)
                + " IS NULL THEN NULL WHEN "
                + toStr(columnList[1], assist, invokerList)
                + "='' OR CHARINDEX(',',"
                + toStr(columnList[0], assist, invokerList)
                + ")>0 THEN 0 WHEN "
                + findInSetSearch(columnList, assist, invokerList)
                + "=0 THEN 0 ELSE LEN("
                + findInSetPrefix(columnList, assist, invokerList)
                + ")-LEN(REPLACE("
                + findInSetPrefix(columnList, assist, invokerList)
                + ",',',''))+1 END";
    }

    private String findInSetSearch(
            Statement[] columnList,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return "CHARINDEX("
                + joinedFindInSetValue(
                columnList[0],
                assist,
                invokerList
        )
                + ","
                + joinedFindInSetValue(
                columnList[1],
                assist,
                invokerList
        )
                + ")";
    }

    private String findInSetPrefix(
            Statement[] columnList,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return "LEFT("
                + joinedFindInSetValue(
                columnList[1],
                assist,
                invokerList
        )
                + ","
                + findInSetSearch(columnList, assist, invokerList)
                + "-1)";
    }

    private String joinedFindInSetValue(
            Statement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return "','+" + toStr(statement, assist, invokerList) + "+','";
    }

    @Override
    protected String toString(FunctionStatement.LocateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length > 2) {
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
                        + "<=0 THEN 0 ELSE CHARINDEX("
                        + toStr(columnList[0], assist, invokerList)
                        + ","
                        + toStr(columnList[1], assist, invokerList)
                        + ","
                        + toStr(columnList[2], assist, invokerList)
                        + ") END";
            }
        }
        return "CHARINDEX(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.DateForMatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (!supportsFormatFunction()) {
            throw new AntlrException(
                    getName() + "方言不支持FORMAT，无法无损翻译DATE_FORMAT"
            );
        }
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        String sourcePattern = literalDateFormat(columnList[1], "DATE_FORMAT");
        validateDateFormat(sourcePattern);
        String pattern = AntlrUtil.replace(
                toStr(columnList[1], assist, invokerList),
                dateFormatMap
        );
        return "FORMAT(" + toStr(columnList[0], assist, invokerList) + "," + pattern + ")";
    }

    @Override
    protected String toString(FunctionStatement.ToCharStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length == 1) {
            return "CONVERT(NVARCHAR(MAX),"
                    + toStr(columnList[0], assist, invokerList)
                    + ")";
        }
        if (!supportsFormatFunction()) {
            throw new AntlrException(
                    getName() + "方言不支持FORMAT，无法无损翻译带格式的TO_CHAR"
            );
        }
        literalDateFormat(columnList[1], "TO_CHAR");
        String pattern = AntlrUtil.replace(
                toStr(columnList[1], assist, invokerList),
                oracleDateFormatMap
        );
        return "FORMAT(" + toStr(columnList[0], assist, invokerList)
                + "," + pattern + ")";
    }

    @Override
    protected String toString(FunctionStatement.ToNumberStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length > 1) {
            throw new AntlrException(
                    "SQL Server方言无法无损翻译带数字格式掩码的TO_NUMBER"
            );
        }
        return "CONVERT(DECIMAL(38,10),"
                + toStr(columnList[0], assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(FunctionStatement.ToDateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqlServerDateTimeConversion(
                statement,
                assist,
                invokerList,
                false
        );
    }

    @Override
    protected String toString(FunctionStatement.ToTimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqlServerDateTimeConversion(
                statement,
                assist,
                invokerList,
                true
        );
    }

    /**
     * SQL Server 没有可复用的动态格式字符串，只能映射到带确定 style 编号的 CONVERT。
     * 未列入白名单的格式因结果依赖区域设置而拒绝转换。
     */
    private String sqlServerDateTimeConversion(
            FunctionStatement statement,
            Assist assist,
            List<Invoker> invokerList,
            boolean timestamp
    ) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length < 2
                || !(columnList[1] instanceof SymbolStatement.StrStatement)) {
            throw new AntlrException(
                    "SQL Server方言无法无损翻译动态日期转换格式"
            );
        }
        String pattern = ((SymbolStatement.StrStatement) columnList[1])
                .getValue()
                .toUpperCase();
        String type;
        String style;
        switch (pattern) {
            case "YYYY-MM-DD":
                type = "DATE";
                style = "23";
                break;
            case "YYYYMMDD":
                type = "DATE";
                style = "112";
                break;
            case "YYYY/MM/DD":
                type = "DATE";
                style = "111";
                break;
            case "MM/DD/YYYY":
                type = "DATE";
                style = "101";
                break;
            case "DD/MM/YYYY":
                type = "DATE";
                style = "103";
                break;
            case "MM-DD-YYYY":
                type = "DATE";
                style = "110";
                break;
            case "DD-MM-YYYY":
                type = "DATE";
                style = "105";
                break;
            case "YYYY-MM-DD HH24:MI:SS":
                type = "DATETIME";
                style = "120";
                break;
            case "YYYY-MM-DD\"T\"HH24:MI:SS":
                type = "DATETIME";
                style = "126";
                break;
            case "HH24:MI:SS":
                type = "TIME";
                style = "108";
                break;
            default:
                throw new AntlrException(
                        "SQL Server方言无法无损翻译日期转换格式：" + pattern
                );
        }
        if (timestamp && "DATE".equals(type)) {
            type = "DATETIME";
        }
        return "CONVERT(" + type + ","
                + toStr(columnList[0], assist, invokerList)
                + "," + style + ")";
    }

    private String literalDateFormat(Statement statement, String functionName)
            throws AntlrException {
        if (!(statement instanceof SymbolStatement.StrStatement)) {
            throw new AntlrException(
                    "SQL Server方言无法无损翻译动态" + functionName + "格式"
            );
        }
        return ((SymbolStatement.StrStatement) statement).getValue();
    }

    private void validateDateFormat(String pattern) throws AntlrException {
        int length = pattern.length();
        for (int i = 0; i < length; i++) {
            if (pattern.charAt(i) != '%') {
                continue;
            }
            if (i + 1 >= length) {
                throw new AntlrException(
                        "SQL Server方言无法无损翻译DATE_FORMAT格式：" + pattern
                );
            }
            char directive = pattern.charAt(++i);
            if (directive == '%') {
                continue;
            }
            if (!dateFormatMap.containsKey("%" + directive)) {
                throw new AntlrException(
                        "SQL Server方言无法无损翻译DATE_FORMAT格式：" + pattern
                );
            }
        }
    }

    @Override
    protected String toString(FunctionStatement.StrToDateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        Statement patternStatement = columnList[1];
        if (!(patternStatement instanceof SymbolStatement.StrStatement)) {
            throw new AntlrException(
                    "SQL Server方言无法无损翻译动态STR_TO_DATE格式"
            );
        }
        String pattern =
                ((SymbolStatement.StrStatement) patternStatement).getValue();
        String type;
        String style;
        switch (pattern) {
            case "%Y-%m-%d":
                type = "DATE";
                style = "23";
                break;
            case "%Y%m%d":
                type = "DATE";
                style = "112";
                break;
            case "%Y/%m/%d":
                type = "DATE";
                style = "111";
                break;
            case "%m/%d/%Y":
                type = "DATE";
                style = "101";
                break;
            case "%d/%m/%Y":
                type = "DATE";
                style = "103";
                break;
            case "%m-%d-%Y":
                type = "DATE";
                style = "110";
                break;
            case "%d-%m-%Y":
                type = "DATE";
                style = "105";
                break;
            case "%Y-%m-%d %H:%i:%s":
                type = "DATETIME";
                style = "120";
                break;
            case "%Y-%m-%dT%H:%i:%s":
                type = "DATETIME";
                style = "126";
                break;
            case "%H:%i:%s":
                type = "TIME";
                style = "108";
                break;
            default:
                throw new AntlrException(
                        "SQL Server方言无法无损翻译STR_TO_DATE格式：" + pattern
                );
        }
        return "CONVERT(" + type + ","
                + toStr(columnList[0], assist, invokerList)
                + "," + style + ")";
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
    protected String toString(CastTypeStatement.CharCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS NVARCHAR(MAX))";
    }

    @Override
    protected String toString(CastTypeStatement.TimeCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS TIME)";
    }

    @Override
    protected String toString(ConvertTypeStatement.SignedConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT(BIGINT," + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.UnSignedConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT(BIGINT," + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.FloatConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT(REAL," + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.DoubleConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT(FLOAT," + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(CastTypeStatement.DoubleCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS FLOAT)";
    }

    @Override
    protected String toString(CastTypeStatement.FloatCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS REAL)";
    }

    @Override
    protected String toString(ConvertTypeStatement.CharConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT(NVARCHAR(MAX)," + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.DateConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT(DATE," + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.TimeConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT(TIME," + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.DateTimeConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT(DATETIME," + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.DecimalConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CONVERT(DECIMAL" + toStr(statement.getParamStatement(), assist, invokerList)
                + "," + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(LimitStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        StringBuilder builder = new StringBuilder();
        if (statement.isOffset()) {
            if (statement.getSecond() != null) {
                builder.append("OFFSET " + toStr(statement.getSecond(), assist, invokerList));
            }
            builder.append(" ROWS FETCH NEXT " + toStr(statement.getFirst(), assist, invokerList) + " ROWS ONLY");
        } else {
            if (statement.getSecond() != null) {
                builder.append("OFFSET " + toStr(statement.getFirst(), assist, invokerList));
                builder.append(" ROWS FETCH NEXT " + toStr(statement.getSecond(), assist, invokerList) + " ROWS ONLY");
            } else {
                builder.append("OFFSET 0");
                builder.append(" ROWS FETCH NEXT " + toStr(statement.getFirst(), assist, invokerList) + " ROWS ONLY");
            }
        }
        return builder.toString();
    }

    @Override
    protected String toString(FunctionStatement.SubStrStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        Integer literalStart = integerLiteral(columnList[1]);
        Integer literalLength = columnList.length > 2
                ? integerLiteral(columnList[2])
                : null;
        // 正数位置且长度已知时直接使用 SUBSTRING，避免为常见调用生成庞大的 CASE。
        if (literalStart != null && literalStart > 0
                && (columnList.length < 3
                || (literalLength != null && literalLength > 0))) {
            if (columnList.length > 2) {
                return "SUBSTRING("
                        + sqlServerText(columnList[0], assist, invokerList)
                        + "," + literalStart
                        + "," + toStr(columnList[2], assist, invokerList)
                        + ")";
            }
            return "SUBSTRING("
                    + sqlServerText(columnList[0], assist, invokerList)
                    + "," + literalStart
                    + "," + sqlServerCharLength(columnList[0], assist, invokerList)
                    + ")";
        }
        boolean hasLength = columnList.length > 2;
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
                .append(">0 THEN SUBSTRING(")
                .append(sqlServerText(columnList[0], assist, invokerList))
                .append(",")
                .append(toStr(columnList[1], assist, invokerList))
                .append(",");
        if (hasLength) {
            builder.append(toStr(columnList[2], assist, invokerList));
        } else {
            builder.append(sqlServerCharLength(columnList[0], assist, invokerList));
        }
        // MySQL 允许负起点从末尾计数，且 0/非正长度返回空串，需要在 SQL Server 上补齐分支。
        builder.append(") WHEN -(")
                .append(toStr(columnList[1], assist, invokerList))
                .append(")<=")
                .append(sqlServerCharLength(columnList[0], assist, invokerList))
                .append(" THEN SUBSTRING(")
                .append(sqlServerText(columnList[0], assist, invokerList))
                .append(",")
                .append(sqlServerCharLength(columnList[0], assist, invokerList))
                .append("+(")
                .append(toStr(columnList[1], assist, invokerList))
                .append(")+1,");
        if (hasLength) {
            builder.append(toStr(columnList[2], assist, invokerList));
        } else {
            builder.append("-(")
                    .append(toStr(columnList[1], assist, invokerList));
            builder.append(")");
        }
        return builder.append(") ELSE '' END").toString();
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
    protected String toString(FunctionStatement.TrimStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "RTRIM(LTRIM(" + toStr(statement.getParamsStatement(), assist, invokerList) + "))";
    }

    @Override
    protected String toString(FunctionStatement.LeftStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqlServerLeftRight("LEFT", statement, assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.RightStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqlServerLeftRight("RIGHT", statement, assist, invokerList);
    }

    private String sqlServerLeftRight(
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
                + function + "("
                + sqlServerText(columnList[0], assist, invokerList)
                + ","
                + toStr(columnList[1], assist, invokerList)
                + ") END";
    }

    @Override
    protected String toString(FunctionStatement.CharLengthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqlServerCharLength(
                statement.getParamsStatement(),
                assist,
                invokerList
        );
    }

    private String sqlServerText(
            Statement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        // 统一转为 NVARCHAR(MAX)，避免 VARCHAR 长度限制和 Unicode 字符丢失。
        return "CONVERT(NVARCHAR(MAX),"
                + toStr(statement, assist, invokerList)
                + ")";
    }

    private String sqlServerCharLength(
            Statement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        // LEN 会忽略尾部空格，追加并减去一个非空白字符才能得到真实字符数。
        return "LEN("
                + sqlServerText(statement, assist, invokerList)
                + "+'x')-1";
    }

    @Override
    protected String toString(FunctionStatement.LengthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATALENGTH(CONVERT(VARCHAR(MAX),"
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + "))";
    }

    @Override
    protected String toString(FunctionStatement.LpadStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return "CASE WHEN "
                + toStr(columns[0], assist, invokerList)
                + " IS NULL OR "
                + toStr(columns[1], assist, invokerList)
                + " IS NULL OR "
                + toStr(columns[2], assist, invokerList)
                + " IS NULL THEN NULL WHEN "
                + toStr(columns[1], assist, invokerList)
                + "<=0 THEN '' WHEN "
                + sqlServerCharLength(columns[0], assist, invokerList)
                + ">="
                + toStr(columns[1], assist, invokerList)
                + " THEN LEFT("
                + sqlServerText(columns[0], assist, invokerList)
                + ","
                + toStr(columns[1], assist, invokerList)
                + ") ELSE LEFT(REPLICATE("
                + sqlServerText(columns[2], assist, invokerList)
                + ","
                + toStr(columns[1], assist, invokerList)
                + "),"
                + toStr(columns[1], assist, invokerList)
                + "-"
                + "("
                + sqlServerCharLength(columns[0], assist, invokerList)
                + ")"
                + ")+"
                + sqlServerText(columns[0], assist, invokerList)
                + " END";
    }

    @Override
    protected String toString(FunctionStatement.RpadStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return "CASE WHEN "
                + toStr(columns[0], assist, invokerList)
                + " IS NULL OR "
                + toStr(columns[1], assist, invokerList)
                + " IS NULL OR "
                + toStr(columns[2], assist, invokerList)
                + " IS NULL THEN NULL WHEN "
                + toStr(columns[1], assist, invokerList)
                + "<=0 THEN '' WHEN "
                + sqlServerCharLength(columns[0], assist, invokerList)
                + ">="
                + toStr(columns[1], assist, invokerList)
                + " THEN LEFT("
                + sqlServerText(columns[0], assist, invokerList)
                + ","
                + toStr(columns[1], assist, invokerList)
                + ") ELSE "
                + sqlServerText(columns[0], assist, invokerList)
                + "+LEFT(REPLICATE("
                + sqlServerText(columns[2], assist, invokerList)
                + ","
                + toStr(columns[1], assist, invokerList)
                + "),"
                + toStr(columns[1], assist, invokerList)
                + "-"
                + "("
                + sqlServerCharLength(columns[0], assist, invokerList)
                + ")"
                + ") END";
    }

    @Override
    protected String toString(FunctionStatement.Atan2Statement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "ATN2(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.CeilStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CEILING(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.CeilingStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CEILING(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.LnStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LOG(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.LogStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length < 2) {
            return "LOG(" + toStr(columnList[0], assist, invokerList) + ")";
        }
        return "LOG(" + toStr(columnList[1], assist, invokerList)
                + ")/LOG(" + toStr(columnList[0], assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.Log2Statement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LOG(" + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")/LOG(2)";
    }

    @Override
    protected String toString(FunctionStatement.Log10Statement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LOG10(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.PowStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "POWER(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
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
        if (((ListColumnStatement) statement.getParamsStatement()).getColumnList().length == 1) {
            return "ROUND(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",0)";
        } else {
            return "ROUND(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
        }
    }

    @Override
    protected String toString(FunctionStatement.ModStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return "(" + toStr(columnList[0], assist, invokerList)
                + "%" + toStr(columnList[1], assist, invokerList) + ")";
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
    protected String toString(FunctionStatement.TruncateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        // 用 SIGN、ABS 和 FLOOR 保持 MySQL 的向零截断，并避免 SQL Server 除法的整数截断。
        return "SIGN("
                + toStr(columnList[0], assist, invokerList)
                + ")*FLOOR(ABS("
                + toStr(columnList[0], assist, invokerList)
                + ")*POWER(CONVERT(FLOAT,10),"
                + "("
                + toStr(columnList[1], assist, invokerList)
                + ")))*POWER(CONVERT(FLOAT,10),-("
                + toStr(columnList[1], assist, invokerList)
                + "))";
    }


    @Override
    protected String toString(FunctionStatement.DateAddStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        ListColumnStatement listColumnStatement = (ListColumnStatement) statement.getParamsStatement();
        Statement[] columnList = listColumnStatement.getColumnList();
        Statement rightStatement = columnList[1];
        if (rightStatement instanceof IntervalStatement) {
            Statement intervalParamstatement = ((IntervalStatement) rightStatement).getStatement();
            Statement leftStatement = columnList[0];
            String right = toStr(intervalParamstatement, assist, invokerList);
            String left = toStr(leftStatement, assist, invokerList);
            if (intervalParamstatement instanceof SymbolStatement.StrStatement) {
                right = right.substring(1, right.length() - 1);
            }
            switch (rightStatement.getNameId()) {
                case 849271629://YearIntervalStatement
                    return "DATEADD(yy," + right + "," + left + ")";
                case -729227010://QuarterIntervalStatement
                    return "DATEADD(qq," + right + "," + left + ")";
                case 2023754666://MonthIntervalStatement
                    return "DATEADD(mm," + right + "," + left + ")";
                case -266778506://WeekIntervalStatement
                    return "DATEADD(wk," + right + "," + left + ")";
                case 1435635214://DayIntervalStatement
                    return "DATEADD(dd," + right + "," + left + ")";
                case 2048430214://HourIntervalStatement
                    return "DATEADD(hh," + right + "," + left + ")";
                case 2068434518://MinuteIntervalStatement
                    return "DATEADD(mi," + right + "," + left + ")";
                case -1888568330://SecondIntervalStatement
                    return "DATEADD(ss," + right + "," + left + ")";
                default:
                    break;
            }
        }
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.DateSubStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        ListColumnStatement listColumnStatement = (ListColumnStatement) statement.getParamsStatement();
        Statement[] columnList = listColumnStatement.getColumnList();
        Statement rightStatement = columnList[1];
        if (rightStatement instanceof IntervalStatement) {
            Statement intervalParamstatement = ((IntervalStatement) rightStatement).getStatement();
            Statement leftStatement = columnList[0];
            String right = toStr(intervalParamstatement, assist, invokerList);
            String left = toStr(leftStatement, assist, invokerList);
            if (intervalParamstatement instanceof SymbolStatement.StrStatement) {
                right = right.substring(1, right.length() - 1);
            }
            right = "-(" + right + ")";
            switch (rightStatement.getNameId()) {
                case 849271629://YearIntervalStatement
                    return "DATEADD(yy," + right + "," + left + ")";
                case -729227010://QuarterIntervalStatement
                    return "DATEADD(qq," + right + "," + left + ")";
                case 2023754666://MonthIntervalStatement
                    return "DATEADD(mm," + right + "," + left + ")";
                case -266778506://WeekIntervalStatement
                    return "DATEADD(wk," + right + "," + left + ")";
                case 1435635214://DayIntervalStatement
                    return "DATEADD(dd," + right + "," + left + ")";
                case 2048430214://HourIntervalStatement
                    return "DATEADD(hh," + right + "," + left + ")";
                case 2068434518://MinuteIntervalStatement
                    return "DATEADD(mi," + right + "," + left + ")";
                case -1888568330://SecondIntervalStatement
                    return "DATEADD(ss," + right + "," + left + ")";
                default:
                    break;
            }
        }
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.CurDateStatement statement, Assist assist, List<Invoker> invokerList) {
        return "CAST(GETDATE() AS DATE)";
    }

    @Override
    protected String toString(FunctionStatement.CurrentDateStatement statement, Assist assist, List<Invoker> invokerList) {
        return "CAST(GETDATE() AS DATE)";
    }

    @Override
    protected String toString(FunctionStatement.CurTimeStatement statement, Assist assist, List<Invoker> invokerList) {
        return "CAST(GETDATE() AS TIME)";
    }

    @Override
    protected String toString(FunctionStatement.CurrentTimeStatement statement, Assist assist, List<Invoker> invokerList) {
        return "CAST(GETDATE() AS TIME)";
    }

    @Override
    protected String toString(FunctionStatement.DateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getParamsStatement(), assist, invokerList) + " AS DATE)";
    }

    @Override
    protected String toString(FunctionStatement.TimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getParamsStatement(), assist, invokerList) + " AS DATETIME)";
    }

    @Override
    protected String toString(FunctionStatement.UnixTimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        String value = columns.length == 0
                ? "GETDATE()"
                : toStr(columns[0], assist, invokerList);
        return "DATEDIFF(second,'1970-01-01 00:00:00'," + value + ")";
    }

    @Override
    protected String toString(FunctionStatement.FromUnixTimeStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        String date = "DATEADD(second," + toStr(columns[0], assist, invokerList)
                + ",'1970-01-01 00:00:00')";
        if (columns.length > 1) {
            if (!supportsFormatFunction()) {
                throw new AntlrException(
                        getName() + "方言不支持FORMAT，无法无损翻译带格式的FROM_UNIXTIME"
                );
            }
            String sourcePattern = literalDateFormat(
                    columns[1],
                    "FROM_UNIXTIME"
            );
            validateDateFormat(sourcePattern);
            String pattern = AntlrUtil.replace(
                    toStr(columns[1], assist, invokerList),
                    dateFormatMap
            );
            return "FORMAT(" + date + "," + pattern + ")";
        }
        return date;
    }

    @Override
    protected String toString(FunctionStatement.DateDiffStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATEDIFF(dd," + toStr(((ListColumnStatement) statement.getParamsStatement()).getColumnList()[1], assist, invokerList) + "," + toStr(((ListColumnStatement) statement.getParamsStatement()).getColumnList()[0], assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.DayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATEPART(" + "dd," + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.DayOfWeekStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "((DATEPART(weekday,"
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")+@@DATEFIRST-1)%7)+1";
    }

    @Override
    protected String toString(FunctionStatement.WeekDayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "(DATEPART(weekday,"
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")+@@DATEFIRST-2)%7";
    }

    @Override
    protected String toString(FunctionStatement.DayOfYearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATEPART(" + "dy," + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.HourStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATEPART(" + "hh," + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.MinuteStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATEPART(" + "mi," + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.LastDayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(DATEADD(dd,-DATEPART(dd,DATEADD(m,1,"
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")),DATEADD(m,1,"
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")) AS DATE)";
    }

    @Override
    protected String toString(FunctionStatement.MonthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATEPART(" + "m," + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.NowStatement statement, Assist assist, List<Invoker> invokerList) {
        return "GETDATE()";
    }

    @Override
    protected String toString(FunctionStatement.SysDateStatement statement, Assist assist, List<Invoker> invokerList) {
        return "GETDATE()";
    }

    @Override
    protected String toString(FunctionStatement.QuarterStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATEPART(" + "q," + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.SecondStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATEPART(" + "s," + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.WeekOfYearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        // 先按 @@DATEFIRST 归一化到星期一，再以该 ISO 周的星期四确定所属年份和周序号。
        String expression =
                "(DATEPART(weekday," + toStr(statement.getParamsStatement(), assist, invokerList)
                        + ")+@@DATEFIRST-2)%7";
        return "((DATEPART(dy,DATEADD(dd,3-"
                + expression
                + ","
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + "))-1)/7)+1";
    }

    @Override
    protected String toString(FunctionStatement.YearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATEPART(" + "yy," + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.YearExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATEPART(yy," + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.QuarterExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATEPART(qq," + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.MonthExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATEPART(mm," + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.WeekExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATEPART(wk," + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.DayExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATEPART(dd," + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.HourExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATEPART(hh," + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.MinuteExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATEPART(mi," + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.SecondExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATEPART(ss," + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.IsNullStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CASE WHEN "
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + " IS NULL THEN 1 ELSE 0 END";
    }

    @Override
    protected String toString(FunctionStatement.IfNullStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "ISNULL(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.IfStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        String condition;
        if (columnList[0] instanceof ConditionStatement) {
            condition = toStr(columnList[0], assist, invokerList);
        } else {
            condition = toStr(columnList[0], assist, invokerList) + "<>0";
        }
        return "CASE WHEN " + condition + " THEN " + toStr(columnList[1], assist, invokerList) + " ELSE " + toStr(columnList[2], assist, invokerList) + " END";
    }

    @Override
    protected String toString(ConditionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        OperStatement oper = statement.getOper();
        switch (oper.getNameId()) {
            case -236816094://LLMStatement
            {
                String left = toStr(statement.getLeft(), assist, invokerList);
                String right = toStr(statement.getRight(), assist, invokerList);
                return left + "*POWER(2," + right + ")";
            }
            case -1654093342://RRMStatement
            {
                String left = toStr(statement.getLeft(), assist, invokerList);
                String right = toStr(statement.getRight(), assist, invokerList);
                return left + "/POWER(2," + right + ")";
            }
            case 1602604526://ADDStatement
            {
                Statement leftStatement = statement.getLeft();
                Statement rightStatement = statement.getRight();
                if (rightStatement instanceof IntervalStatement) {
                    Statement intervalParamstatement = ((IntervalStatement) rightStatement).getStatement();
                    String right = toStr(intervalParamstatement, assist, invokerList);
                    String left = toStr(leftStatement, assist, invokerList);
                    if (intervalParamstatement instanceof SymbolStatement.StrStatement) {
                        right = right.substring(1, right.length() - 1);
                    }
                    switch (rightStatement.getNameId()) {
                        case 849271629://YearIntervalStatement
                            return "DATEADD(yy," + right + "," + left + ")";
                        case -729227010://QuarterIntervalStatement
                            return "DATEADD(qq," + right + "," + left + ")";
                        case 2023754666://MonthIntervalStatement
                            return "DATEADD(mm," + right + "," + left + ")";
                        case -266778506://WeekIntervalStatement
                            return "DATEADD(wk," + right + "," + left + ")";
                        case 1435635214://DayIntervalStatement
                            return "DATEADD(dd," + right + "," + left + ")";
                        case 2048430214://HourIntervalStatement
                            return "DATEADD(hh," + right + "," + left + ")";
                        case 2068434518://MinuteIntervalStatement
                            return "DATEADD(mi," + right + "," + left + ")";
                        case -1888568330://SecondIntervalStatement
                            return "DATEADD(ss," + right + "," + left + ")";
                        default:
                            break;
                    }
                }
                return toStr(leftStatement, assist, invokerList) + "+" + toStr(rightStatement, assist, invokerList);
            }
            case -459248849://SUBStatement
            {
                Statement leftStatement = statement.getLeft();
                Statement rightStatement = statement.getRight();
                if (rightStatement instanceof IntervalStatement) {
                    Statement intervalParamstatement = ((IntervalStatement) rightStatement).getStatement();
                    String right = toStr(intervalParamstatement, assist, invokerList);
                    String left = toStr(leftStatement, assist, invokerList);
                    if (intervalParamstatement instanceof SymbolStatement.StrStatement) {
                        right = right.substring(1, right.length() - 1);
                    }
                    right = "-(" + right + ")";
                    switch (rightStatement.getNameId()) {
                        case 849271629://YearIntervalStatement
                            return "DATEADD(yy," + right + "," + left + ")";
                        case -729227010://QuarterIntervalStatement
                            return "DATEADD(qq," + right + "," + left + ")";
                        case 2023754666://MonthIntervalStatement
                            return "DATEADD(mm," + right + "," + left + ")";
                        case -266778506://WeekIntervalStatement
                            return "DATEADD(wk," + right + "," + left + ")";
                        case 1435635214://DayIntervalStatement
                            return "DATEADD(dd," + right + "," + left + ")";
                        case 2048430214://HourIntervalStatement
                            return "DATEADD(hh," + right + "," + left + ")";
                        case 2068434518://MinuteIntervalStatement
                            return "DATEADD(mi," + right + "," + left + ")";
                        case -1888568330://SecondIntervalStatement
                            return "DATEADD(ss," + right + "," + left + ")";
                        default:
                            break;
                    }
                }
                return toStr(leftStatement, assist, invokerList) + "-" + toStr(rightStatement, assist, invokerList);
            }
            default:
                return super.toString(statement, assist, invokerList);
        }
    }

    @Override
    protected String toString(UnionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (statement.isAll() && !"UNION".equals(statement.getOperator())) {
            throw new AntlrException(
                    "SQL Server方言不支持" + statement.getOperator() + " ALL"
            );
        }
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected void checkValuesTableConstructor() {
    }

    @Override
    protected String toString(ValuesRowStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return toStr(statement.getValues(), assist, invokerList);
    }
}
