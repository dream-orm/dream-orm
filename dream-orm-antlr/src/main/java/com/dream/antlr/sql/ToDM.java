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
 * 达梦数据库方言。
 * 使用与 Oracle 接近的函数体系，但保留达梦自身的类型和语法边界。
 */
public class ToDM extends ToPubSQL {
    private final Map<String, String> replaceMap = new HashMap<>();

    public ToDM() {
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
        // 当前达梦无损基线不支持 LISTAGG(DISTINCT ...)，避免生成可能失败的表达式。
        if (statement.isDistinct()) {
            throw new AntlrException(
                    "达梦方言无法无损翻译GROUP_CONCAT(DISTINCT ...)"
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
        // 达梦的 || 会把 NULL 当成空串，CASE 用于恢复 MySQL CONCAT 的 NULL 传播语义。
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
        if (columnList.length == 1) {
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
    protected String toString(FunctionStatement.ExtractStatement.QuarterExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(TO_CHAR(" + toStr(statement.getStatement(), assist, invokerList) + ",'q'))";
    }

    @Override
    protected String toString(FunctionStatement.ExtractStatement.WeekExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(TO_CHAR(" + toStr(statement.getStatement(), assist, invokerList) + ",'ww'))";
    }

    @Override
    protected String toString(FunctionStatement.StrToDateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        validateDateFormat(columnList[1], "STR_TO_DATE");
        String pattern = AntlrUtil.replace(toStr(columnList[1], assist, invokerList), replaceMap);
        return "TO_DATE(" + toStr(columnList[0], assist, invokerList) + "," + pattern + ")";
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
                    "达梦方言无法无损翻译动态" + functionName + "格式"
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
                        "达梦方言无法无损翻译日期格式：" + pattern
                );
            }
            char directive = pattern.charAt(++i);
            if (directive != '%' && !replaceMap.containsKey("%" + directive)) {
                throw new AntlrException(
                        "达梦方言无法无损翻译日期格式：" + pattern
                );
            }
        }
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
        // 动态数量不能直接拼成 INTERVAL 字面量，年月单位与其他单位使用不同的转换函数。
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
    protected String toString(CastTypeStatement.SignedCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS BIGINT)";
    }

    @Override
    protected String toString(CastTypeStatement.UnSignedCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS BIGINT)";
    }

    @Override
    protected String toString(CastTypeStatement.CharCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_CHAR(" + toStr(statement.getStatement(), assist, invokerList) + ")";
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
    protected String toString(ConvertTypeStatement.CharConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_CHAR(" + toStr(statement.getStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.FloatConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS FLOAT)";
    }

    @Override
    protected String toString(ConvertTypeStatement.DoubleConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList) + " AS DOUBLE)";
    }

    @Override
    protected String toString(ConvertTypeStatement.DecimalConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList)
                + " AS DECIMAL" + toStr(statement.getParamStatement(), assist, invokerList) + ")";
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
    protected String toString(FunctionStatement.CharLengthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LENGTH(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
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
    protected String toString(FunctionStatement.Log2Statement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LOG(2," + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.PowStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "POWER(" + toStr(statement.getParamsStatement(), assist, invokerList) + ")";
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
    protected String toString(FunctionStatement.DateDiffStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns =
                ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return "TRUNC(CAST(" + toStr(columns[0], assist, invokerList)
                + " AS DATE))-TRUNC(CAST("
                + toStr(columns[1], assist, invokerList)
                + " AS DATE))";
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
    protected String toString(FunctionStatement.WeekOfYearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TO_NUMBER(TO_CHAR(" + toStr(statement.getParamsStatement(), assist, invokerList) + ",'IW'))";
    }

    @Override
    protected String toString(UnionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        String operator = statement.getOperator();
        if (statement.isAll() && !"UNION".equals(operator)) {
            throw new AntlrException("达梦方言不支持" + operator + " ALL");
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

    /*
     * 达梦 DDL 只启用与关系模型一致的建表、索引、修改列和重命名能力；
     * 数据库级语句、IF EXISTS、批量删表等语法差异会明确拒绝。
     */
    @Override
    protected boolean ddlStandardSupported() {
        return true;
    }

    @Override
    protected boolean ddlDropIndexUsesOnTable() {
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
    protected boolean ddlSupportsTruncate() {
        return true;
    }

    @Override
    protected boolean ddlSupportsModifyColumn() {
        return true;
    }

    @Override
    protected boolean ddlSupportsMultipleAlterActions() {
        return false;
    }

    @Override
    protected boolean ddlSupportsDropForeignKey() {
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
    protected boolean ddlDropForeignKeyAsConstraint() {
        return true;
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
        return "MODIFY " + renderColumn(action.getColumn(), assist, invokerList);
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
    protected String ddlTypeName(String typeName) throws AntlrException {
        switch (typeName.toUpperCase(Locale.ROOT)) {
            case "BOOLEAN":
            case "BOOL":
                return "BIT";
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
            case "JSON":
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
    protected String ddlAutoIncrementClause() {
        return " IDENTITY(1,1)";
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
            return null;
        }
        if ("CASCADE".equals(action) || "SET NULL".equals(action)) {
            return action;
        }
        throw ddlUnsupported("外键动作" + action);
    }
}
