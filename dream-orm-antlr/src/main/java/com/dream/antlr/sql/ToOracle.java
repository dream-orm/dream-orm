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
 * Oracle 12c+ 方言。
 * 使用 OFFSET/FETCH 分页，并将 MySQL 函数改写为 Oracle 的日期、字符串与分析函数。
 */
public class ToOracle extends ToPubSQL {
    private final Map<String, String> replaceMap = new HashMap<>();

    public ToOracle() {
        replaceMap.put("%Y", "yyyy");
        replaceMap.put("%y", "yy");
        replaceMap.put("%c", "FMMM");
        replaceMap.put("%m", "mm");
        replaceMap.put("%d", "dd");
        replaceMap.put("%e", "FMDD");
        replaceMap.put("%H", "HH24");
        replaceMap.put("%k", "FMHH24");
        replaceMap.put("%h", "HH");
        replaceMap.put("%I", "HH");
        replaceMap.put("%l", "FMHH");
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
        replaceMap.put("%f", "FF6");
        replaceMap.put("%r", "HH:MI:SS AM");
        replaceMap.put("%v", "IW");
    }

    @Override
    protected void checkNamedWindows() throws AntlrException {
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
    protected void checkForUpdateStatement(ForUpdateStatement statement)
            throws AntlrException {
        if (statement.isShare()) {
            throw new AntlrException(getName() + "方言不支持FOR SHARE");
        }
        if (statement.getOfList() != null) {
            throw new AntlrException(getName() + "方言不支持FOR UPDATE OF table语法");
        }
    }

    @Override
    protected String toString(InsertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkInsertStatement(statement);
        Statement tableStatement = statement.getTable();
        Statement columnsStatement = statement.getColumns();
        Statement valuesStatement = statement.getValues();
        String table = toStr(tableStatement, assist, invokerList);
        String column = toStr(columnsStatement, assist, invokerList);
        String value = toStr(valuesStatement, assist, invokerList);
        if ("".equals(column)) {
            column = " ";
        }
        if (valuesStatement instanceof InsertStatement.ValuesStatement) {
            String paramValue = value.substring(7, value.length() - 1);
            String[] paramValueSplit = paramValue.split("\\),\\(");
            if (paramValueSplit.length > 1) {
                StringBuilder builder = new StringBuilder();
                for (String item : paramValueSplit) {
                    builder.append(" INTO ").append(table).append(column).append("VALUES").append("(").append(item).append(")");
                }
                return "INSERT ALL" + builder + " SELECT 1 FROM DUAL";
            }
        }
        return "INSERT INTO " + table + column + value;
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
        // Oracle 12c 的 LISTAGG 不支持 DISTINCT，不能通过其他函数无条件保持去重语义。
        if (statement.isDistinct()) {
            throw new AntlrException(
                    "Oracle 12c基线方言无法无损翻译GROUP_CONCAT(DISTINCT ...)"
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
        String orderStr;
        if (order != null) {
            orderStr = toStr(order, assist, invokerList);
        } else {
            // WITHIN GROUP 是 LISTAGG 的必填结构，无排序要求时显式指定常量排序。
            orderStr = "ORDER BY NULL";
        }
        return "LISTAGG(" + builder + ") WITHIN GROUP(" + orderStr + ")";
    }

    @Override
    protected String toString(FunctionStatement.ConcatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length == 0) {
            return "''";
        }
        // Oracle 的 || 会把 NULL 当成空串，CASE 用于恢复 MySQL CONCAT 遇 NULL 返回 NULL 的语义。
        StringBuilder condition = new StringBuilder();
        for (int i = 0; i < columnList.length; i++) {
            if (i > 0) {
                condition.append(" OR ");
            }
            condition.append(toStr(columnList[i], assist, invokerList))
                    .append(" IS NULL");
        }
        if (columnList.length == 1) {
            return "CASE WHEN " + condition + " THEN NULL ELSE TO_CHAR("
                    + toStr(columnList[0], assist, invokerList) + ") END";
        }
        StringBuilder values = new StringBuilder();
        for (int i = 0; i < columnList.length; i++) {
            if (i > 0) {
                values.append("||");
            }
            values.append(toStr(columnList[i], assist, invokerList));
        }
        return "CASE WHEN " + condition + " THEN NULL ELSE "
                + values + " END";
    }

    @Override
    protected String toString(FunctionStatement.ConcatWsStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length == 0) {
            return "''";
        }
        if (columnList.length < 2) {
            return "CASE WHEN "
                    + toStr(columnList[0], assist, invokerList)
                    + " IS NULL THEN NULL ELSE '' END";
        }
        // 分隔符为 NULL 时整体返回 NULL；普通值为 NULL 时跳过该值及其分隔符。
        StringBuilder builder = new StringBuilder("CASE WHEN ")
                .append(toStr(columnList[0], assist, invokerList))
                .append(" IS NULL THEN NULL ELSE SUBSTR(");
        for (int i = 1; i < columnList.length; i++) {
            if (i > 1) {
                builder.append("||");
            }
            builder.append("CASE WHEN ")
                    .append(toStr(columnList[i], assist, invokerList))
                    .append(" IS NULL THEN '' ELSE ")
                    .append(toStr(columnList[0], assist, invokerList))
                    .append("||")
                    .append(toStr(columnList[i], assist, invokerList))
                    .append(" END");
        }
        builder.append(",LENGTH(")
                .append(toStr(columnList[0], assist, invokerList))
                .append(")+1) END");
        return builder.toString();
    }

    @Override
    protected String toString(FunctionStatement.RepeatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return "CASE WHEN "
                + toStr(columnList[1], assist, invokerList)
                + "<=0 THEN '' ELSE LPAD("
                + toStr(columnList[0], assist, invokerList)
                + ",LENGTH("
                + toStr(columnList[0], assist, invokerList)
                + ")*"
                + toStr(columnList[1], assist, invokerList)
                + ","
                + toStr(columnList[0], assist, invokerList)
                + ") END";
    }

    @Override
    protected String toString(FunctionStatement.LocateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length > 2) {
            Integer position = integerLiteral(columnList[2]);
            if (position != null) {
                if (position <= 0) {
                    return "CASE WHEN "
                            + toStr(columnList[0], assist, invokerList)
                            + " IS NULL OR "
                            + toStr(columnList[1], assist, invokerList)
                            + " IS NULL THEN NULL ELSE 0 END";
                }
            } else {
                return "CASE WHEN "
                        + toStr(columnList[2], assist, invokerList)
                        + " IS NULL OR "
                        + toStr(columnList[0], assist, invokerList)
                        + " IS NULL OR "
                        + toStr(columnList[1], assist, invokerList)
                        + " IS NULL THEN NULL WHEN "
                        + toStr(columnList[2], assist, invokerList)
                        + "<=0 THEN 0 ELSE INSTR("
                        + toStr(columnList[1], assist, invokerList)
                        + ","
                        + toStr(columnList[0], assist, invokerList)
                        + ","
                        + toStr(columnList[2], assist, invokerList)
                        + ") END";
            }
        }
        StringBuilder builder = new StringBuilder("INSTR(")
                .append(toStr(columnList[1], assist, invokerList))
                .append(",")
                .append(toStr(columnList[0], assist, invokerList));
        if (columnList.length > 2) {
            builder.append(",")
                    .append(toStr(columnList[2], assist, invokerList));
        }
        return builder.append(")").toString();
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
    protected String toString(FunctionStatement.FindInSetStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return "CASE WHEN "
                + toStr(columnList[0], assist, invokerList)
                + " IS NULL OR "
                + toStr(columnList[1], assist, invokerList)
                + " IS NULL THEN NULL WHEN "
                + toStr(columnList[1], assist, invokerList)
                + "='' OR INSTR("
                + toStr(columnList[0], assist, invokerList)
                + ",',')>0 THEN 0 WHEN "
                + findInSetSearch(columnList, assist, invokerList)
                + "=0 THEN 0 WHEN "
                + findInSetSearch(columnList, assist, invokerList)
                + "=1 THEN 1 ELSE LENGTH("
                + findInSetPrefix(columnList, assist, invokerList)
                + ")-LENGTH(REPLACE("
                + findInSetPrefix(columnList, assist, invokerList)
                + ",',',''))+1 END";
    }

    private String findInSetSearch(
            Statement[] columnList,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return "INSTR("
                + joinedFindInSetValue(
                columnList[1],
                assist,
                invokerList
        )
                + ","
                + joinedFindInSetValue(
                columnList[0],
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
        return "SUBSTR("
                + joinedFindInSetValue(
                columnList[1],
                assist,
                invokerList
        )
                + ",1,"
                + findInSetSearch(columnList, assist, invokerList)
                + "-1)";
    }

    private String joinedFindInSetValue(
            Statement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        // 在列表两端补边界逗号，后续位置判断才不会把元素子串误当成完整元素。
        return "','||" + toStr(statement, assist, invokerList) + "||','";
    }

    @Override
    protected String toString(FunctionStatement.DateForMatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        validateDateFormat(columnList[1], "DATE_FORMAT");
        String pattern = AntlrUtil.replace(toStr(columnList[1], assist, invokerList), replaceMap);
        return "TO_CHAR(" + toStr(columnList[0], assist, invokerList) + "," + pattern + ")";
    }

    private void validateDateFormat(Statement statement, String functionName)
            throws AntlrException {
        if (!(statement instanceof SymbolStatement.StrStatement)) {
            throw new AntlrException(
                    "Oracle方言无法无损翻译动态" + functionName + "格式"
            );
        }
        String pattern =
                ((SymbolStatement.StrStatement) statement).getValue();
        for (int i = 0; i < pattern.length(); i++) {
            if (pattern.charAt(i) != '%') {
                continue;
            }
            if (i + 1 >= pattern.length()) {
                throw new AntlrException(
                        "Oracle方言无法无损翻译日期格式：" + pattern
                );
            }
            char directive = pattern.charAt(++i);
            if (directive != '%' && !replaceMap.containsKey("%" + directive)) {
                throw new AntlrException(
                        "Oracle方言无法无损翻译日期格式：" + pattern
                );
            }
        }
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.QuarterExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(TO_CHAR(" + toStr(statement.getStatement(), assist, invokerList) + ",'q'))";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.WeekExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(TO_CHAR(" + toStr(statement.getStatement(), assist, invokerList) + ",'ww'))";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.HourExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(TO_CHAR(" + toStr(statement.getStatement(), assist, invokerList) + ",'hh24'))";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.MinuteExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(TO_CHAR(" + toStr(statement.getStatement(), assist, invokerList) + ",'mi'))";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.SecondExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(TO_CHAR(" + toStr(statement.getStatement(), assist, invokerList) + ",'ss'))";
    }

    @Override
    protected String toString(FunctionStatement.StrToDateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        validateDateFormat(columnList[1], "STR_TO_DATE");
        String pattern = AntlrUtil.replace(toStr(columnList[1], assist, invokerList), replaceMap);
        return "TO_DATE(" + toStr(columnList[0], assist, invokerList) + "," + pattern + ")";
    }

    @Override
    protected String toString(CastTypeStatement.SignedCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(CastTypeStatement.UnSignedCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(CastTypeStatement.CharCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_CHAR(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(CastTypeStatement.DateCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_DATE(" + toStr(statement.getStatement(), assist, invokerList) + ",'yyyy-mm-dd')";
    }

    @Override
    protected String toString(CastTypeStatement.DateTimeCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_DATE(" + toStr(statement.getStatement(), assist, invokerList) + ",'yyyy-mm-dd hh24:mi:ss')";
    }

    @Override
    protected String toString(CastTypeStatement.TimeCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw new AntlrException(
                "Oracle方言没有TIME数据类型，无法无损翻译CAST AS TIME"
        );
    }

    @Override
    protected String toString(ConvertTypeStatement.SignedConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.UnSignedConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.CharConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_CHAR(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.FloatConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS BINARY_FLOAT)";
    }

    @Override
    protected String toString(ConvertTypeStatement.DoubleConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS BINARY_DOUBLE)";
    }

    @Override
    protected String toString(CastTypeStatement.DoubleCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS BINARY_DOUBLE)";
    }

    @Override
    protected String toString(CastTypeStatement.FloatCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS BINARY_FLOAT)";
    }

    @Override
    protected String toString(ConvertTypeStatement.DecimalConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS DECIMAL" + toStr(statement.getParamStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.DateConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_DATE(" + toStr(statement.getStatement(), assist, invokerList) + ",'yyyy-mm-dd')";
    }

    @Override
    protected String toString(ConvertTypeStatement.DateTimeConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_DATE(" + toStr(statement.getStatement(), assist, invokerList) + ",'yyyy-mm-dd hh24:mi:ss')";
    }

    @Override
    protected String toString(ConvertTypeStatement.TimeConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw new AntlrException(
                "Oracle方言没有TIME数据类型，无法无损翻译CONVERT(...TIME)"
        );
    }

    @Override
    protected String toString(LimitStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        StringBuilder builder = new StringBuilder();
        if (statement.isOffset()) {
            if (statement.getSecond() != null) {
                builder.append("OFFSET " + toStr(statement.getSecond(), assist, invokerList));
            } else {
                builder.append("OFFSET 0");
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
    protected String toString(FunctionStatement.CharLengthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LENGTH(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.LengthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LENGTHB(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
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
    protected String toString(FunctionStatement.ReverseStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw new AntlrException(
                "Oracle方言不支持无损翻译REVERSE函数"
        );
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
        return "SUBSTR(" + toStr(((ListColumnStatement) statement.getParamsStatement()).getColumnList()[0], assist, invokerList) + ",1," + toStr(((ListColumnStatement) statement.getParamsStatement()).getColumnList()[1], assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.RightStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "SUBSTR(" + toStr(((ListColumnStatement) statement.getParamsStatement()).getColumnList()[0], assist, invokerList) + ",-(" + toStr(((ListColumnStatement) statement.getParamsStatement()).getColumnList()[1], assist, invokerList) + "))";
    }

    @Override
    protected String toString(FunctionStatement.SubStrStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList[1] instanceof SymbolStatement.NumberStatement) {
            String value =
                    ((SymbolStatement.NumberStatement) columnList[1]).getValue();
            if ("0".equals(value)) {
                return "CASE WHEN "
                        + toStr(columnList[0], assist, invokerList)
                        + " IS NULL THEN NULL ELSE '' END";
            }
            return super.toString(statement, assist, invokerList);
        }
        StringBuilder builder = new StringBuilder("CASE WHEN ")
                .append(toStr(columnList[0], assist, invokerList))
                .append(" IS NULL OR ")
                .append(toStr(columnList[1], assist, invokerList))
                .append(" IS NULL THEN NULL WHEN ")
                .append(toStr(columnList[1], assist, invokerList))
                .append("=0 THEN '' ELSE SUBSTR(")
                .append(toStr(columnList[0], assist, invokerList))
                .append(",")
                .append(toStr(columnList[1], assist, invokerList));
        if (columnList.length > 2) {
            builder.append(",")
                    .append(toStr(columnList[2], assist, invokerList));
        }
        return builder.append(") END").toString();
    }

    @Override
    protected String toString(FunctionStatement.SpaceStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        String length = toStr(statement.getParamsStatement(), assist, invokerList);
        return "CASE WHEN " + length + "<=0 THEN '' ELSE LPAD(' '," + toStr(statement.getParamsStatement(), assist, invokerList) + ",' ') END";
    }

    @Override
    protected String toString(FunctionStatement.CeilingStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CEIL(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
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
    protected String toString(FunctionStatement.PiStatement statement, Assist assist, List<Invoker> invokerList) {
        return "3.14159265358979";
    }

    @Override
    protected String toString(FunctionStatement.PowStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "POWER(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.RandStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (((ListColumnStatement) statement.getParamsStatement()).getColumnList().length > 0) {
            throw new AntlrException(
                    "Oracle方言无法无损翻译带种子的RAND"
            );
        }
        return "DBMS_RANDOM.VALUE";
    }

    @Override
    protected String toString(FunctionStatement.TruncateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        // 用 SIGN、ABS 和 FLOOR 保持 MySQL 的向零截断，并覆盖负数和负小数位。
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
        return intervalExpression(statement.getStatement(), "DAY", 7, assist, invokerList);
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
     * 字面量可写成 Oracle INTERVAL；动态数量必须借助 NUMTOYMINTERVAL/NUMTODSINTERVAL。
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
            if ("YEAR".equals(unit) || "MONTH".equals(unit)) {
                return "NUMTOYMINTERVAL(" + factor + ",'" + unit + "')";
            }
            return "NUMTODSINTERVAL(" + factor + ",'" + unit + "')";
        }
        if (numStatement instanceof SymbolStatement.StrStatement) {
            value = value.substring(1, value.length() - 1);
        }
        if (multiplier != 1) {
            value = String.valueOf(Integer.parseInt(value) * multiplier);
        }
        return "INTERVAL '" + value + "' " + unit;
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
        return "TRUNC(SYSDATE)";
    }

    @Override
    protected String toString(FunctionStatement.CurrentDateStatement statement, Assist assist, List<Invoker> invokerList) {
        return "TRUNC(SYSDATE)";
    }

    @Override
    protected String toString(FunctionStatement.CurTimeStatement statement, Assist assist, List<Invoker> invokerList) {
        return "SYSDATE";
    }

    @Override
    protected String toString(FunctionStatement.CurrentTimeStatement statement, Assist assist, List<Invoker> invokerList) {
        return "SYSDATE";
    }

    @Override
    protected String toString(FunctionStatement.DateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TRUNC(CAST(" + toStr(statement.getParamsStatement(), assist, invokerList) + " AS DATE))";
    }

    @Override
    protected String toString(FunctionStatement.TimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getParamsStatement(), assist, invokerList) + " AS TIMESTAMP)";
    }

    @Override
    protected String toString(FunctionStatement.UnixTimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        ListColumnStatement params =
                (ListColumnStatement) statement.getParamsStatement();
        Statement[] columns = params.getColumnList();
        String value = columns.length == 0
                ? "SYSDATE"
                : toStr(columns[0], assist, invokerList);
        return "ROUND((CAST(" + value + " AS DATE)-TO_DATE('1970-01-01','YYYY-MM-DD'))*86400)";
    }

    @Override
    protected String toString(FunctionStatement.FromUnixTimeStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        String date = "TO_DATE('1970-01-01 00:00:00','YYYY-MM-DD HH24:MI:SS')+("
                + toStr(columns[0], assist, invokerList)
                + "/86400)";
        if (columns.length > 1) {
            validateDateFormat(columns[1], "FROM_UNIXTIME");
            String pattern = AntlrUtil.replace(
                    toStr(columns[1], assist, invokerList),
                    replaceMap
            );
            return "TO_CHAR(" + date + "," + pattern + ")";
        }
        return date;
    }

    @Override
    protected String toString(FunctionStatement.DateDiffStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return "TRUNC(CAST(" + toStr(columns[0], assist, invokerList)
                + " AS DATE))-TRUNC(CAST("
                + toStr(columns[1], assist, invokerList)
                + " AS DATE))";
    }

    @Override
    protected String toString(FunctionStatement.DayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'dd'))";
    }

    @Override
    protected String toString(FunctionStatement.DayOfWeekStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "MOD(TRUNC(CAST("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + " AS DATE))-TRUNC(CAST("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + " AS DATE),'IW')+1,7)+1";
    }

    @Override
    protected String toString(FunctionStatement.WeekDayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TRUNC(CAST("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + " AS DATE))-TRUNC(CAST("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + " AS DATE),'IW')";
    }

    @Override
    protected String toString(FunctionStatement.DayOfYearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'ddd'))";
    }

    @Override
    protected String toString(FunctionStatement.HourStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'hh24'))";
    }

    @Override
    protected String toString(FunctionStatement.MinuteStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'mi'))";
    }

    @Override
    protected String toString(FunctionStatement.MonthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'mm'))";
    }

    @Override
    protected String toString(FunctionStatement.NowStatement statement, Assist assist, List<Invoker> invokerList) {
        return "SYSDATE";
    }

    @Override
    protected String toString(FunctionStatement.SysDateStatement statement, Assist assist, List<Invoker> invokerList) {
        return "SYSDATE";
    }

    @Override
    protected String toString(FunctionStatement.QuarterStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'q'))";
    }

    @Override
    protected String toString(FunctionStatement.SecondStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'ss'))";
    }

    @Override
    protected String toString(FunctionStatement.WeekOfYearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'IW'))";
    }

    @Override
    protected String toString(FunctionStatement.YearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'yyyy'))";
    }

    @Override
    protected String toString(FunctionStatement.IsNullStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DECODE(" + toStr(statement.getParamsStatement(), assist, invokerList) + ", null,1,0)";
    }

    @Override
    protected String toString(FunctionStatement.IfNullStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "NVL(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.NullIfStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return super.toString(statement, assist, invokerList);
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
    protected String toString(CaseStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(ConditionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        OperStatement oper = statement.getOper();
        switch (oper.getNameId()) {
            case 105041637://BITANDStatement
                return "BITAND(" + toStr(statement.getLeft(), assist, invokerList) + "," + toStr(statement.getRight(), assist, invokerList) + ")";
            case -233322561://BITORStatement
            {
                return toStr(statement.getLeft(), assist, invokerList)
                        + toStr(statement.getRight(), assist, invokerList)
                        + "-BITAND("
                        + toStr(statement.getLeft(), assist, invokerList)
                        + ","
                        + toStr(statement.getRight(), assist, invokerList)
                        + ")";
            }
            case -1474196255://BITXORStatement
            {
                return toStr(statement.getLeft(), assist, invokerList)
                        + toStr(statement.getRight(), assist, invokerList)
                        + "-2*BITAND("
                        + toStr(statement.getLeft(), assist, invokerList)
                        + ","
                        + toStr(statement.getRight(), assist, invokerList)
                        + ")";
            }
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
            default:
                return super.toString(statement, assist, invokerList);
        }
    }

    @Override
    protected String toString(OverStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        WindowSpecificationStatement specification = statement.getSpecification();
        if (specification != null
                && specification.getOrderStatement() == null) {
            OrderStatement orderStatement = new OrderStatement();
            orderStatement.setStatement(
                    new SymbolStatement.LetterStatement("null")
            );
            specification.setOrderStatement(orderStatement);
        }
        return super.toString(statement, assist, invokerList);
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
    protected String toString(UnionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        String operator = statement.getOperator();
        if (statement.isAll() && !"UNION".equals(operator)) {
            throw new AntlrException("Oracle方言不支持" + operator + " ALL");
        }
        if ("EXCEPT".equals(operator)) {
            operator = "MINUS";
        }
        String sql = (statement.getLeft() == null
                ? ""
                : toStr(statement.getLeft(), assist, invokerList) + " ")
                + operator
                + (statement.isAll() ? " ALL " : " ")
                + toStr(statement.getStatement(), assist, invokerList);
        if (statement.getNext() != null) {
            sql += " " + toStr(
                    statement.getNext(),
                    assist,
                    invokerList
            );
        }
        return sql;
    }

    @Override
    protected String toString(AliasStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return toStr(statement.getColumn(), assist, invokerList)
                + " "
                + toStr(statement.getAlias(), assist, invokerList)
                + (statement.getColumns() != null
                ? toStr(statement.getColumns(), assist, invokerList)
                : "");
    }

    /*
     * DDL 以 Oracle 12c 为基线。Oracle 11g 会继续继承这里的常见语法，
     * 并在 ToOracle11 中关闭 12c 才支持的 IDENTITY 能力。
     */
    @Override
    protected boolean ddlStandardSupported() {
        return true;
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
    protected boolean ddlSupportsTruncate() {
        return true;
    }

    @Override
    protected boolean ddlSupportsModifyColumn() {
        return true;
    }

    @Override
    protected boolean ddlSupportsDropPrimaryKey() {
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
    protected String ddlViewAlterPrefix() {
        return "CREATE OR REPLACE VIEW ";
    }

    @Override
    protected String ddlViewCheckOptionSuffix(String checkOption)
            throws AntlrException {
        if ("LOCAL".equals(checkOption)) {
            throw ddlUnsupported("VIEW LOCAL CHECK OPTION");
        }
        return " WITH CHECK OPTION";
    }

    @Override
    protected boolean ddlSupportsRenameIndex() {
        return true;
    }

    @Override
    protected boolean ddlSupportsIndexExpression() {
        return true;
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
        return " ";
    }

    @Override
    protected String ddlAddColumnKeyword() {
        return "ADD";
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
        for (DdlStatement.ColumnModifier modifier
                : action.getColumn().getModifiers()) {
            if (modifier.getType()
                    == DdlStatement.ColumnModifier.Type.AUTO_INCREMENT
                    || modifier.getType()
                    == DdlStatement.ColumnModifier.Type.PRIMARY_KEY
                    || modifier.getType()
                    == DdlStatement.ColumnModifier.Type.UNIQUE
                    || modifier.getType()
                    == DdlStatement.ColumnModifier.Type.CHECK
                    || modifier.getType()
                    == DdlStatement.ColumnModifier.Type.REFERENCES) {
                throw ddlUnsupported(
                        "ALTER TABLE MODIFY列修饰" + modifier.getType()
                );
            }
        }
        return "MODIFY (" + renderColumn(action.getColumn(), assist, invokerList) + ")";
    }

    @Override
    protected String ddlTypeName(String typeName) throws AntlrException {
        String upper = typeName.toUpperCase(Locale.ROOT);
        switch (upper) {
            case "VARCHAR":
            case "CHARACTER VARYING":
                return "VARCHAR2";
            case "NVARCHAR":
            case "NATIONAL VARCHAR":
                return "NVARCHAR2";
            case "CHARACTER":
                return "CHAR";
            case "BOOLEAN":
            case "BOOL":
                return "NUMBER(1)";
            case "TINYINT":
                return "NUMBER(3)";
            case "SMALLINT":
                return "NUMBER(5)";
            case "MEDIUMINT":
                return "NUMBER(8)";
            case "INT":
            case "INTEGER":
                return "NUMBER(10)";
            case "BIGINT":
                return "NUMBER(19)";
            case "YEAR":
                return "NUMBER(4)";
            case "DECIMAL":
            case "DEC":
            case "NUMERIC":
                return "NUMBER";
            case "DOUBLE":
            case "DOUBLE PRECISION":
            case "REAL":
                return "BINARY_DOUBLE";
            case "DATETIME":
                return "TIMESTAMP";
            case "TINYTEXT":
            case "TEXT":
            case "MEDIUMTEXT":
            case "LONGTEXT":
                return "CLOB";
            case "TINYBLOB":
            case "BLOB":
            case "MEDIUMBLOB":
            case "LONGBLOB":
                return "BLOB";
            case "BINARY":
            case "VARBINARY":
                return "RAW";
            case "TIME":
            case "JSON":
            case "BIT":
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
            case "BOOLEAN":
            case "BOOL":
            case "TINYINT":
            case "SMALLINT":
            case "MEDIUMINT":
            case "INT":
            case "INTEGER":
            case "BIGINT":
            case "YEAR":
            case "DOUBLE":
            case "DOUBLE PRECISION":
            case "REAL":
            case "TINYTEXT":
            case "TEXT":
            case "MEDIUMTEXT":
            case "LONGTEXT":
            case "TINYBLOB":
            case "BLOB":
            case "MEDIUMBLOB":
            case "LONGBLOB":
                return "";
            default:
                return suffix;
        }
    }

    @Override
    protected String ddlAutoIncrementClause() throws AntlrException {
        return " GENERATED BY DEFAULT ON NULL AS IDENTITY";
    }

    @Override
    protected String renderDdlGeneratedColumnModifier(
            DdlStatement.ColumnModifier modifier,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if ("STORED".equals(modifier.getStorage())) {
            throw ddlUnsupported("生成列STORED");
        }
        return " GENERATED ALWAYS AS "
                + toStr(modifier.getExpression(), assist, invokerList);
    }

    @Override
    protected boolean ddlAutoIncrementBeforeModifiers() {
        return true;
    }

    @Override
    protected String ddlForeignKeyAction(String event, String action)
            throws AntlrException {
        if ("UPDATE".equals(event)) {
            throw ddlUnsupported("外键ON UPDATE");
        }
        if ("RESTRICT".equals(action) || "NO ACTION".equals(action)) {
            // Oracle 默认即 NO ACTION，不输出该动作即可保持语义。
            return null;
        }
        if ("CASCADE".equals(action) || "SET NULL".equals(action)) {
            return action;
        }
        throw ddlUnsupported("外键动作" + action);
    }
}
