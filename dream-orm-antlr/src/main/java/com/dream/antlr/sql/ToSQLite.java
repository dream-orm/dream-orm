package com.dream.antlr.sql;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.*;

import java.math.BigInteger;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/**
 * SQLite 方言。
 * 仅输出 SQLite 可执行语法，无法保持语义的 MySQL 扩展会明确拒绝。
 */
public class ToSQLite extends ToPubSQL {
    private final Map<String, String> dateFormatMap = new HashMap<>();

    public ToSQLite() {
        dateFormatMap.put("%Y", "%Y");
        dateFormatMap.put("%y", "%y");
        dateFormatMap.put("%m", "%m");
        dateFormatMap.put("%d", "%d");
        dateFormatMap.put("%H", "%H");
        dateFormatMap.put("%I", "%I");
        dateFormatMap.put("%h", "%I");
        dateFormatMap.put("%i", "%M");
        dateFormatMap.put("%S", "%S");
        dateFormatMap.put("%s", "%S");
        dateFormatMap.put("%T", "%H:%M:%S");
        dateFormatMap.put("%r", "%I:%M:%S %p");
        dateFormatMap.put("%p", "%p");
        dateFormatMap.put("%j", "%j");
        dateFormatMap.put("%w", "%w");
    }

    @Override
    protected void checkNamedWindows() {
    }

    @Override
    protected void checkWindowGroups() {
    }

    @Override
    protected void checkRecursiveWith() {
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
        throw new AntlrException("SQLite方言不支持SELECT锁定子句");
    }

    @Override
    protected String toString(OverStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        WindowSpecificationStatement specification = statement.getSpecification();
        if (specification != null
                && specification.getBaseWindowName() != null) {
            throw new AntlrException(
                    "SQLite方言不支持在OVER内继承基础命名窗口"
            );
        }
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(SymbolStatement.SingleMarkStatement statement, Assist assist, List<Invoker> invokerList) {
        return "\"" + statement.getValue().replace("\"", "\"\"") + "\"";
    }

    @Override
    protected String toString(LimitStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        StringBuilder builder = new StringBuilder();
        if (statement.isOffset()) {
            builder.append("LIMIT ")
                    .append(toStr(statement.getFirst(), assist, invokerList));
            if (statement.getSecond() != null) {
                builder.append(" OFFSET ")
                        .append(toStr(statement.getSecond(), assist, invokerList));
            }
        } else if (statement.getSecond() != null) {
            builder.append("LIMIT ")
                    .append(toStr(statement.getSecond(), assist, invokerList))
                    .append(" OFFSET ")
                    .append(toStr(statement.getFirst(), assist, invokerList));
        } else {
            builder.append("LIMIT ")
                    .append(toStr(statement.getFirst(), assist, invokerList));
        }
        return builder.toString();
    }

    @Override
    protected String toString(UnionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (statement.isAll()
                && !"UNION".equalsIgnoreCase(statement.getOperator())) {
            throw new AntlrException(
                    "SQLite方言不支持"
                            + statement.getOperator()
                            + " ALL"
            );
        }
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(InsertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkInsertStatement(statement);
        if (!statement.isIgnore()) {
            return super.toString(statement, assist, invokerList);
        }
        Statement columns = statement.getColumns();
        return "INSERT OR IGNORE INTO "
                + toStr(statement.getTable(), assist, invokerList)
                + (columns != null
                ? toStr(columns, assist, invokerList)
                : " ")
                + toStr(statement.getValues(), assist, invokerList);
    }

    @Override
    protected String toString(ReplaceIntoStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (statement.getHint() != null
                || statement.getPriority() != null
                || statement.getSetStatement() != null
                || statement.getTable() instanceof TablePartitionStatement) {
            throw new AntlrException(
                    "SQLite方言不支持MySQL的REPLACE修饰符、SET或PARTITION语法"
            );
        }
        Statement columns = statement.getColumns();
        return "REPLACE INTO "
                + toStr(statement.getTable(), assist, invokerList)
                + (columns != null
                ? toStr(columns, assist, invokerList)
                : " ")
                + toStr(statement.getValues(), assist, invokerList);
    }

    @Override
    protected String toString(ConditionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement oper = statement.getOper();
        if (oper instanceof OperStatement.DIVIDEStatement) {
            // SQLite 对两个整数执行整数除法，先转成 REAL 才能保持 MySQL 的浮点除法结果。
            return "(CAST("
                    + toStr(statement.getLeft(), assist, invokerList)
                    + " AS REAL)/CAST("
                    + toStr(statement.getRight(), assist, invokerList)
                    + " AS REAL))";
        }
        if (oper instanceof OperStatement.DIVStatement) {
            // MySQL DIV 始终向零取整；显式转成 INTEGER 可覆盖非整数操作数。
            return "(CAST("
                    + toStr(statement.getLeft(), assist, invokerList)
                    + " AS INTEGER)/CAST("
                    + toStr(statement.getRight(), assist, invokerList)
                    + " AS INTEGER))";
        }
        if (oper instanceof OperStatement.MODStatement) {
            return "("
                    + toStr(statement.getLeft(), assist, invokerList)
                    + "-CAST(("
                    + toStr(statement.getLeft(), assist, invokerList)
                    + ")/("
                    + toStr(statement.getRight(), assist, invokerList)
                    + ") AS INTEGER)*("
                    + toStr(statement.getRight(), assist, invokerList)
                    + "))";
        }
        if (oper instanceof OperStatement.XORStatement) {
            String left = toStr(statement.getLeft(), assist, invokerList);
            String right = toStr(statement.getRight(), assist, invokerList);
            // SQLite 没有布尔 XOR，先保持 NULL 传播，再比较两个操作数归一化后的真假值。
            return "(CASE WHEN (" + left + ") IS NULL OR (" + right
                    + ") IS NULL THEN NULL ELSE (CASE WHEN ("
                    + toStr(statement.getLeft(), assist, invokerList)
                    + ") THEN 1 ELSE 0 END)<>(CASE WHEN ("
                    + toStr(statement.getRight(), assist, invokerList)
                    + ") THEN 1 ELSE 0 END) END)";
        }
        if (oper instanceof OperStatement.BITXORStatement) {
            // SQLite 没有按位异或运算符，用 OR 与 AND 组合成等价公式。
            return "((CAST("
                    + toStr(statement.getLeft(), assist, invokerList)
                    + " AS INTEGER)|CAST("
                    + toStr(statement.getRight(), assist, invokerList)
                    + " AS INTEGER))&~(CAST("
                    + toStr(statement.getLeft(), assist, invokerList)
                    + " AS INTEGER)&CAST("
                    + toStr(statement.getRight(), assist, invokerList)
                    + " AS INTEGER)))";
        }
        if (oper instanceof OperStatement.QuantifiedComparisonStatement) {
            throw new AntlrException(
                    "SQLite方言不支持ANY、SOME或ALL子查询比较"
            );
        }
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(OperStatement.NullSafeEqStatement statement, Assist assist, List<Invoker> invokerList) {
        return " IS ";
    }

    @Override
    protected String toString(OperStatement.JsonExtractOperatorStatement statement, Assist assist, List<Invoker> invokerList) {
        return "->";
    }

    @Override
    protected String toString(OperStatement.JsonUnquoteOperatorStatement statement, Assist assist, List<Invoker> invokerList) {
        return "->>";
    }

    @Override
    protected String toString(OperStatement.RegExpStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw new AntlrException("SQLite方言不支持REGEXP运算符");
    }

    @Override
    protected String toString(OperStatement.SoundsLikeStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw new AntlrException("SQLite方言不支持SOUNDS LIKE运算符");
    }

    @Override
    protected String toString(OperStatement.MemberOfStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw new AntlrException("SQLite方言不支持MEMBER OF运算符");
    }

    @Override
    protected String toString(BinaryStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST("
                + toStr(statement.getStatement(), assist, invokerList)
                + " AS BLOB)";
    }

    @Override
    protected String toString(CollateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        String collation = toStr(statement.getCollation(), assist, invokerList);
        if ("utf8mb4_bin".equalsIgnoreCase(collation)) {
            collation = "BINARY";
        }
        if (!"BINARY".equalsIgnoreCase(collation)
                && !"NOCASE".equalsIgnoreCase(collation)
                && !"RTRIM".equalsIgnoreCase(collation)) {
            throw new AntlrException(
                    "SQLite方言无法无损翻译排序规则：" + collation
            );
        }
        return toStr(statement.getStatement(), assist, invokerList)
                + " COLLATE "
                + collation.toUpperCase(Locale.ROOT);
    }

    @Override
    protected String toString(LiteralStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        String value = statement.getValue();
        String upper = value.toUpperCase(Locale.ROOT);
        if (upper.startsWith("X'")) {
            return value;
        }
        if (upper.startsWith("B'") && value.endsWith("'")) {
            String bits = value.substring(2, value.length() - 1);
            if (bits.isEmpty()) {
                return "X''";
            }
            String hex = new BigInteger(bits, 2)
                    .toString(16)
                    .toUpperCase(Locale.ROOT);
            if ((hex.length() & 1) != 0) {
                hex = "0" + hex;
            }
            return "X'" + hex + "'";
        }
        if (upper.startsWith("0X")) {
            return new BigInteger(value.substring(2), 16).toString();
        }
        if (upper.startsWith("0B")) {
            return new BigInteger(value.substring(2), 2).toString();
        }
        if (upper.startsWith("N'") && value.endsWith("'")) {
            return value.substring(1);
        }
        if (value.startsWith("_")) {
            int quote = value.indexOf('\'');
            if (quote > 1 && value.endsWith("'")) {
                return value.substring(quote);
            }
        }
        throw new AntlrException(
                "SQLite方言不支持该MySQL字面量：" + value
        );
    }

    @Override
    protected String toString(UserVariableStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw new AntlrException("SQLite方言不支持MySQL用户变量");
    }

    @Override
    protected String toString(FunctionStatement.AsciiStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement value = statement.getParamsStatement();
        return "(CASE WHEN ("
                + toStr(value, assist, invokerList)
                + ") IS NULL THEN NULL WHEN CAST("
                + toStr(value, assist, invokerList)
                + " AS TEXT)='' THEN 0 ELSE UNICODE(CAST("
                + toStr(value, assist, invokerList)
                + " AS TEXT)) END)";
    }

    @Override
    protected String toString(FunctionStatement.CharLengthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LENGTH(CAST("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + " AS TEXT))";
    }

    @Override
    protected String toString(FunctionStatement.LengthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LENGTH(CAST("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + " AS BLOB))";
    }

    @Override
    protected String toString(FunctionStatement.ConcatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        if (columns.length == 0) {
            return "''";
        }
        if (columns.length == 1) {
            return "CAST("
                    + toStr(columns[0], assist, invokerList)
                    + " AS TEXT)";
        }
        StringBuilder builder = new StringBuilder("(");
        for (int i = 0; i < columns.length; i++) {
            if (i > 0) {
                builder.append("||");
            }
            builder.append("(")
                    .append(toStr(columns[i], assist, invokerList))
                    .append(")");
        }
        return builder.append(")").toString();
    }

    @Override
    protected String toString(FunctionStatement.GroupConcatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        boolean distinct = statement.isDistinct();
        Statement separator = statement.getSeparator();
        if (distinct && separator != null) {
            throw new AntlrException(
                    "SQLite方言不支持GROUP_CONCAT同时使用DISTINCT和自定义分隔符"
            );
        }
        StringBuilder builder = new StringBuilder("GROUP_CONCAT(");
        if (distinct) {
            builder.append("DISTINCT ");
        }
        builder.append(toStr(
                statement.getParamsStatement(),
                assist,
                invokerList
        ));
        if (separator != null) {
            builder.append(",")
                    .append(toStr(separator, assist, invokerList));
        }
        if (statement.getOrder() != null) {
            builder.append(" ")
                    .append(toStr(
                            statement.getOrder(),
                            assist,
                            invokerList
                    ));
        }
        return builder.append(")").toString();
    }

    @Override
    protected String toString(FunctionStatement.ConcatWsStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        if (columns.length == 0) {
            throw new AntlrException(
                    "SQLite方言无法翻译缺少分隔符的CONCAT_WS"
            );
        }
        if (columns.length == 1) {
            return "(CASE WHEN ("
                    + toStr(columns[0], assist, invokerList)
                    + ") IS NULL THEN NULL ELSE '' END)";
        }
        StringBuilder builder = new StringBuilder("(CASE WHEN (")
                .append(toStr(columns[0], assist, invokerList))
                .append(") IS NULL THEN NULL ELSE SUBSTR(");
        for (int i = 1; i < columns.length; i++) {
            if (i > 1) {
                builder.append("||");
            }
            builder.append("(CASE WHEN (")
                    .append(toStr(columns[i], assist, invokerList))
                    .append(") IS NULL THEN '' ELSE (")
                    .append(toStr(columns[0], assist, invokerList))
                    .append(")||(")
                    .append(toStr(columns[i], assist, invokerList))
                    .append(") END)");
        }
        builder.append(",LENGTH(CAST(")
                .append(toStr(columns[0], assist, invokerList))
                .append(" AS TEXT))+1) END)");
        return builder.toString();
    }

    @Override
    protected String toString(FunctionStatement.StrcmpStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        return "(CASE WHEN ("
                + toStr(columns[0], assist, invokerList)
                + ") IS NULL OR ("
                + toStr(columns[1], assist, invokerList)
                + ") IS NULL THEN NULL WHEN ("
                + toStr(columns[0], assist, invokerList)
                + ")<("
                + toStr(columns[1], assist, invokerList)
                + ") THEN -1 WHEN ("
                + toStr(columns[0], assist, invokerList)
                + ")>("
                + toStr(columns[1], assist, invokerList)
                + ") THEN 1 ELSE 0 END)";
    }

    @Override
    protected String toString(FunctionStatement.FindInSetStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        Statement needle = columns[0];
        Statement list = columns[1];
        return "(CASE WHEN ("
                + toStr(needle, assist, invokerList)
                + ") IS NULL OR ("
                + toStr(list, assist, invokerList)
                + ") IS NULL THEN NULL WHEN ("
                + toStr(list, assist, invokerList)
                + ")='' OR INSTR(("
                + toStr(needle, assist, invokerList)
                + "),',')>0 THEN 0 WHEN "
                + sqliteFindInSetSearch(needle, list, assist, invokerList)
                + "=0 THEN 0 ELSE 1+LENGTH("
                + sqliteFindInSetPrefix(needle, list, assist, invokerList)
                + ")-LENGTH(REPLACE("
                + sqliteFindInSetPrefix(needle, list, assist, invokerList)
                + ",',','')) END)";
    }

    private String sqliteFindInSetSearch(
            Statement needle,
            Statement list,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        // 同时给列表和待查找元素补边界逗号，确保只匹配完整元素。
        return "INSTR(" + sqliteWrappedCommaList(list, assist, invokerList)
                + ",','||(" + toStr(needle, assist, invokerList)
                + ")||',')";
    }

    private String sqliteWrappedCommaList(
            Statement list,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return "(','||(" + toStr(list, assist, invokerList) + ")||',')";
    }

    private String sqliteFindInSetPrefix(
            Statement needle,
            Statement list,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return "SUBSTR(" + sqliteWrappedCommaList(list, assist, invokerList)
                + ",1,"
                + sqliteFindInSetSearch(needle, list, assist, invokerList)
                + "-1)";
    }

    @Override
    protected String toString(FunctionStatement.LcaseStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "LOWER("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(FunctionStatement.UcaseStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "UPPER("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(FunctionStatement.LeftStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqliteLeftRight(statement, false, assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.RightStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqliteLeftRight(statement, true, assist, invokerList);
    }

    /**
     * 用 SQLite SUBSTR 实现 MySQL LEFT/RIGHT，并补齐 NULL 和非正长度语义。
     */
    private String sqliteLeftRight(
            FunctionStatement statement,
            boolean right,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        StringBuilder builder = new StringBuilder("(CASE WHEN (")
                .append(toStr(columns[0], assist, invokerList))
                .append(") IS NULL OR (")
                .append(toStr(columns[1], assist, invokerList))
                .append(") IS NULL THEN NULL WHEN (")
                .append(toStr(columns[1], assist, invokerList))
                .append(")<=0 THEN '' ELSE SUBSTR(CAST(")
                .append(toStr(columns[0], assist, invokerList))
                .append(" AS TEXT),");
        if (right) {
            builder.append("-(")
                    .append(toStr(columns[1], assist, invokerList))
                    .append(")");
        } else {
            builder.append("1");
        }
        return builder.append(",")
                .append(toStr(columns[1], assist, invokerList))
                .append(") END)")
                .toString();
    }

    @Override
    protected String toString(FunctionStatement.SubStrStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        Integer literalStart = integerLiteral(columns[1]);
        if (columns.length > 2) {
            Integer literalLength = integerLiteral(columns[2]);
            if (literalStart != null && literalStart > 0
                    && literalLength != null && literalLength > 0) {
                return "SUBSTR(CAST("
                        + toStr(columns[0], assist, invokerList)
                        + " AS TEXT),"
                        + toStr(columns[1], assist, invokerList)
                        + ","
                        + toStr(columns[2], assist, invokerList)
                        + ")";
            }
            return "(CASE WHEN ("
                    + toStr(columns[0], assist, invokerList)
                    + ") IS NULL OR ("
                    + toStr(columns[1], assist, invokerList)
                    + ") IS NULL OR ("
                    + toStr(columns[2], assist, invokerList)
                    + ") IS NULL THEN NULL WHEN ("
                    + toStr(columns[1], assist, invokerList)
                    + ")=0 OR ("
                    + toStr(columns[2], assist, invokerList)
                    + ")<=0 THEN '' ELSE SUBSTR(CAST("
                    + toStr(columns[0], assist, invokerList)
                    + " AS TEXT),"
                    + toStr(columns[1], assist, invokerList)
                    + ","
                    + toStr(columns[2], assist, invokerList)
                    + ") END)";
        }
        if (literalStart != null && literalStart > 0) {
            return "SUBSTR(CAST("
                    + toStr(columns[0], assist, invokerList)
                    + " AS TEXT),"
                    + toStr(columns[1], assist, invokerList)
                    + ")";
        }
        return "(CASE WHEN ("
                + toStr(columns[0], assist, invokerList)
                + ") IS NULL OR ("
                + toStr(columns[1], assist, invokerList)
                + ") IS NULL THEN NULL WHEN ("
                + toStr(columns[1], assist, invokerList)
                + ")=0 THEN '' ELSE SUBSTR(CAST("
                + toStr(columns[0], assist, invokerList)
                + " AS TEXT),"
                + toStr(columns[1], assist, invokerList)
                + ") END)";
    }

    @Override
    protected String toString(FunctionStatement.TrimStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (!statement.isSpecialSyntax()) {
            return super.toString(statement, assist, invokerList);
        }
        String function = "TRIM";
        if ("LEADING".equals(statement.getMode())) {
            function = "LTRIM";
        } else if ("TRAILING".equals(statement.getMode())) {
            function = "RTRIM";
        }
        StringBuilder builder = new StringBuilder(function)
                .append('(')
                .append(toStr(statement.getSource(), assist, invokerList));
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

    @Override
    protected String toString(FunctionStatement.RepeatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        return sqliteRepeat(
                columns[0],
                columns[1],
                assist,
                invokerList
        );
    }

    @Override
    protected String toString(FunctionStatement.SpaceStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqliteSpace(
                statement.getParamsStatement(),
                assist,
                invokerList
        );
    }

    @Override
    protected String toString(FunctionStatement.LpadStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqlitePad(statement, false, assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.RpadStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqlitePad(statement, true, assist, invokerList);
    }

    /**
     * SQLite 没有 LPAD/RPAD，使用 ZEROBLOB 生成长度单位再替换为填充文本。
     */
    private String sqlitePad(
            FunctionStatement statement,
            boolean right,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        Statement value = columns[0];
        Statement target = columns[1];
        Statement pad = columns[2];
        StringBuilder builder = new StringBuilder("(CASE WHEN (")
                .append(toStr(value, assist, invokerList))
                .append(") IS NULL OR (")
                .append(toStr(target, assist, invokerList))
                .append(") IS NULL OR (")
                .append(toStr(pad, assist, invokerList))
                .append(") IS NULL THEN NULL WHEN (")
                .append(toStr(target, assist, invokerList))
                .append(")<=0 THEN '' WHEN LENGTH(CAST(")
                .append(toStr(value, assist, invokerList))
                .append(" AS TEXT))>=(")
                .append(toStr(target, assist, invokerList))
                .append(") THEN SUBSTR(CAST(")
                .append(toStr(value, assist, invokerList))
                .append(" AS TEXT),1,")
                .append(toStr(target, assist, invokerList))
                .append(") WHEN (")
                .append(toStr(pad, assist, invokerList))
                .append(")='' THEN '' ELSE ");
        if (right) {
            builder.append("CAST(")
                    .append(toStr(value, assist, invokerList))
                    .append(" AS TEXT)||")
                    .append(sqlitePadText(
                            value,
                            target,
                            pad,
                            assist,
                            invokerList
                    ));
        } else {
            builder.append(sqlitePadText(
                            value,
                            target,
                            pad,
                            assist,
                            invokerList
                    ))
                    .append("||CAST(")
                    .append(toStr(value, assist, invokerList))
                    .append(" AS TEXT)");
        }
        return builder.append(" END)").toString();
    }

    private String sqlitePadText(
            Statement value,
            Statement target,
            Statement pad,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        String missing = sqlitePadMissingLength(
                value,
                target,
                assist,
                invokerList
        );
        return "SUBSTR(REPLACE(HEX(ZEROBLOB(CAST(" + missing
                + " AS INTEGER))),'00',CAST("
                + toStr(pad, assist, invokerList)
                + " AS TEXT)),1,"
                + sqlitePadMissingLength(
                value,
                target,
                assist,
                invokerList
        )
                + ")";
    }

    private String sqlitePadMissingLength(
            Statement value,
            Statement target,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return "((" + toStr(target, assist, invokerList)
                + ")-LENGTH(CAST("
                + toStr(value, assist, invokerList)
                + " AS TEXT)))";
    }

    @Override
    protected String toString(FunctionStatement.ReverseStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw new AntlrException("SQLite方言不支持REVERSE函数");
    }

    @Override
    protected String toString(FunctionStatement.LocateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        if (columns.length == 2) {
            return "INSTR(CAST("
                    + toStr(columns[1], assist, invokerList)
                    + " AS TEXT),CAST("
                    + toStr(columns[0], assist, invokerList)
                    + " AS TEXT))";
        }
        Integer literalPosition = integerLiteral(columns[2]);
        if (literalPosition != null && literalPosition <= 0) {
            return "(CASE WHEN ("
                    + toStr(columns[0], assist, invokerList)
                    + ") IS NULL OR ("
                    + toStr(columns[1], assist, invokerList)
                    + ") IS NULL THEN NULL ELSE 0 END)";
        }
        return "(CASE WHEN ("
                + toStr(columns[2], assist, invokerList)
                + ") IS NULL OR ("
                + toStr(columns[0], assist, invokerList)
                + ") IS NULL OR ("
                + toStr(columns[1], assist, invokerList)
                + ") IS NULL THEN NULL WHEN ("
                + toStr(columns[2], assist, invokerList)
                + ")<=0 THEN 0 ELSE CASE "
                + sqliteLocateSearch(columns, assist, invokerList)
                + "+("
                + toStr(columns[2], assist, invokerList)
                + ") WHEN ("
                + toStr(columns[2], assist, invokerList)
                + ") THEN 0 ELSE "
                + sqliteLocateSearch(columns, assist, invokerList)
                + "+("
                + toStr(columns[2], assist, invokerList)
                + ")-1 END END)";
    }

    private String sqliteLocateSearch(
            Statement[] columns,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        // INSTR 返回的是从 pos 开始切片后的相对位置，调用方负责换算回原字符串位置。
        return "INSTR(SUBSTR(CAST("
                + toStr(columns[1], assist, invokerList)
                + " AS TEXT),"
                + toStr(columns[2], assist, invokerList)
                + "),CAST("
                + toStr(columns[0], assist, invokerList)
                + " AS TEXT))";
    }

    private String sqliteRepeat(
            Statement value,
            Statement count,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return "(CASE WHEN ("
                + toStr(value, assist, invokerList)
                + ") IS NULL OR ("
                + toStr(count, assist, invokerList)
                + ") IS NULL THEN NULL WHEN ("
                + toStr(count, assist, invokerList)
                + ")<=0 THEN '' ELSE REPLACE(HEX(ZEROBLOB(CAST("
                + toStr(count, assist, invokerList)
                + " AS INTEGER))),'00',CAST("
                + toStr(value, assist, invokerList)
                + " AS TEXT)) END)";
    }

    private String sqliteSpace(
            Statement count,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return "(CASE WHEN ("
                + toStr(count, assist, invokerList)
                + ") IS NULL THEN NULL WHEN ("
                + toStr(count, assist, invokerList)
                + ")<=0 THEN '' ELSE REPLACE(HEX(ZEROBLOB(CAST("
                + toStr(count, assist, invokerList)
                + " AS INTEGER))),'00',' ') END)";
    }

    @Override
    protected String toString(FunctionStatement.CotStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "(1.0/TAN("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + "))";
    }

    @Override
    protected String toString(FunctionStatement.LogStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        return (columns.length == 1 ? "LN(" : "LOG(")
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(FunctionStatement.PowStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "POW("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(FunctionStatement.PowerStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "POW("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(FunctionStatement.ModStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        return "("
                + toStr(columns[0], assist, invokerList)
                + "-CAST(("
                + toStr(columns[0], assist, invokerList)
                + ")/("
                + toStr(columns[1], assist, invokerList)
                + ") AS INTEGER)*("
                + toStr(columns[1], assist, invokerList)
                + "))";
    }

    @Override
    protected String toString(FunctionStatement.PiStatement statement, Assist assist, List<Invoker> invokerList) {
        return "PI()";
    }

    @Override
    protected String toString(FunctionStatement.RandStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        if (columns.length > 0) {
            throw new AntlrException("SQLite方言不支持带种子的RAND");
        }
        return "((RANDOM()&9223372036854775807)/9223372036854775808.0)";
    }

    @Override
    protected String toString(FunctionStatement.TruncateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        return "(TRUNC(("
                + toStr(columns[0], assist, invokerList)
                + ")*POW(10,("
                + toStr(columns[1], assist, invokerList)
                + ")))/POW(10,("
                + toStr(columns[1], assist, invokerList)
                + ")))";
    }

    @Override
    protected String toString(FunctionStatement.NowStatement statement, Assist assist, List<Invoker> invokerList) {
        return "DATETIME('now','localtime')";
    }

    @Override
    protected String toString(FunctionStatement.SysDateStatement statement, Assist assist, List<Invoker> invokerList) {
        return "DATETIME('now','localtime')";
    }

    @Override
    protected String toString(FunctionStatement.CurDateStatement statement, Assist assist, List<Invoker> invokerList) {
        return "DATE('now','localtime')";
    }

    @Override
    protected String toString(FunctionStatement.CurrentDateStatement statement, Assist assist, List<Invoker> invokerList) {
        return "DATE('now','localtime')";
    }

    @Override
    protected String toString(FunctionStatement.CurTimeStatement statement, Assist assist, List<Invoker> invokerList) {
        return "TIME('now','localtime')";
    }

    @Override
    protected String toString(FunctionStatement.CurrentTimeStatement statement, Assist assist, List<Invoker> invokerList) {
        return "TIME('now','localtime')";
    }

    @Override
    protected String toString(FunctionStatement.DateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATE("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(FunctionStatement.TimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATETIME("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(FunctionStatement.DateForMatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        return "STRFTIME(" + sqliteDateFormat(columns[1]) + ","
                + toStr(columns[0], assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.StrToDateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw new AntlrException(
                "SQLite方言不支持按任意格式解析日期的STR_TO_DATE"
        );
    }

    @Override
    protected String toString(FunctionStatement.FromUnixTimeStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        String value = toStr(columns[0], assist, invokerList);
        if (columns.length > 1) {
            return "STRFTIME(" + sqliteDateFormat(columns[1]) + "," + value
                    + ",'unixepoch','localtime')";
        }
        return "DATETIME(" + value + ",'unixepoch','localtime')";
    }

    @Override
    protected String toString(FunctionStatement.UnixTimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        String value = columns.length == 0
                ? "'now'"
                : toStr(columns[0], assist, invokerList);
        return "CAST(STRFTIME('%s'," + value
                + (columns.length == 0 ? "" : ",'utc'")
                + ") AS INTEGER)";
    }

    @Override
    protected String toString(FunctionStatement.DateAddStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqliteDateModify(statement, 1, assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.DateSubStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqliteDateModify(statement, -1, assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.DateDiffStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        return "CAST(JULIANDAY(DATE("
                + toStr(columns[0], assist, invokerList)
                + "))-JULIANDAY(DATE("
                + toStr(columns[1], assist, invokerList)
                + ")) AS INTEGER)";
    }

    @Override
    protected String toString(FunctionStatement.DayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqliteDatePart("%d", statement, assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.DayOfWeekStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "(CAST("
                + sqliteDatePart("%w", statement, assist, invokerList)
                + " AS INTEGER)+1)";
    }

    @Override
    protected String toString(FunctionStatement.DayOfYearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqliteDatePart("%j", statement, assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.WeekDayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "((CAST("
                + sqliteDatePart("%w", statement, assist, invokerList)
                + " AS INTEGER)+6)%7)";
    }

    @Override
    protected String toString(FunctionStatement.WeekOfYearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST((CAST(STRFTIME('%j',DATE(("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + "),'-3 days','weekday 4')) AS INTEGER)-1)/7+1 AS INTEGER)";
    }

    @Override
    protected String toString(FunctionStatement.HourStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqliteDatePart("%H", statement, assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.MinuteStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqliteDatePart("%M", statement, assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.SecondStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqliteDatePart("%S", statement, assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.MonthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqliteDatePart("%m", statement, assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.QuarterStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "((CAST("
                + sqliteDatePart("%m", statement, assist, invokerList)
                + " AS INTEGER)+2)/3)";
    }

    @Override
    protected String toString(FunctionStatement.YearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return sqliteDatePart("%Y", statement, assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.LastDayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATE("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ",'start of month','+1 month','-1 day')";
    }

    @Override
    protected String toString(FunctionStatement.IfNullStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "IFNULL("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(FunctionStatement.IsNullStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        String value = toStr(
                statement.getParamsStatement(),
                assist,
                invokerList
        );
        return "(CASE WHEN (" + value + ") IS NULL THEN 1 ELSE 0 END)";
    }

    @Override
    protected String toString(FunctionStatement.IfStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        return "IIF(" + toStr(columns[0], assist, invokerList) + ","
                + toStr(columns[1], assist, invokerList) + ","
                + toStr(columns[2], assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ToCharStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        if (columns.length > 1) {
            throw new AntlrException(
                    "SQLite方言不支持TO_CHAR格式掩码"
            );
        }
        return "CAST(" + toStr(columns[0], assist, invokerList)
                + " AS TEXT)";
    }

    @Override
    protected String toString(FunctionStatement.ToNumberStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        if (columns.length > 1) {
            throw new AntlrException(
                    "SQLite方言不支持TO_NUMBER格式掩码"
            );
        }
        return "CAST(" + toStr(columns[0], assist, invokerList)
                + " AS NUMERIC)";
    }

    @Override
    protected String toString(FunctionStatement.ToDateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        if (columns.length > 1) {
            throw new AntlrException(
                    "SQLite方言不支持TO_DATE格式掩码"
            );
        }
        return "DATE(" + toStr(columns[0], assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.ToTimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        if (columns.length > 1) {
            throw new AntlrException(
                    "SQLite方言不支持TO_TIMESTAMP格式掩码"
            );
        }
        return "DATETIME(" + toStr(columns[0], assist, invokerList) + ")";
    }

    @Override
    protected String toString(FunctionStatement.JsonExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "JSON_EXTRACT("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(FunctionStatement.JsonUnquoteStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "JSON_EXTRACT("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ",'$')";
    }

    @Override
    protected String toString(FunctionStatement.JsonObjectStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "JSON_OBJECT("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(FunctionStatement.JsonArrayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "JSON_ARRAY("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(FunctionStatement.JsonArrayAggStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "JSON_GROUP_ARRAY("
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(CastTypeStatement.SignedCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList)
                + " AS INTEGER)";
    }

    @Override
    protected String toString(CastTypeStatement.UnSignedCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw new AntlrException("SQLite方言不支持UNSIGNED类型转换");
    }

    @Override
    protected String toString(CastTypeStatement.FloatCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList)
                + " AS REAL)";
    }

    @Override
    protected String toString(CastTypeStatement.DoubleCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList)
                + " AS REAL)";
    }

    @Override
    protected String toString(CastTypeStatement.CharCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList)
                + " AS TEXT)";
    }

    @Override
    protected String toString(CastTypeStatement.DateCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATE(" + toStr(statement.getStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(CastTypeStatement.TimeCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TIME(" + toStr(statement.getStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(CastTypeStatement.DateTimeCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATETIME("
                + toStr(statement.getStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(CastTypeStatement.DecimalCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList)
                + " AS NUMERIC)";
    }

    @Override
    protected String toString(CastTypeStatement.JsonCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "JSON(" + toStr(statement.getStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.SignedConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList)
                + " AS INTEGER)";
    }

    @Override
    protected String toString(ConvertTypeStatement.UnSignedConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw new AntlrException("SQLite方言不支持UNSIGNED类型转换");
    }

    @Override
    protected String toString(ConvertTypeStatement.FloatConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList)
                + " AS REAL)";
    }

    @Override
    protected String toString(ConvertTypeStatement.DoubleConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList)
                + " AS REAL)";
    }

    @Override
    protected String toString(ConvertTypeStatement.CharConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList)
                + " AS TEXT)";
    }

    @Override
    protected String toString(ConvertTypeStatement.DateConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATE(" + toStr(statement.getStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.TimeConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "TIME(" + toStr(statement.getStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.DateTimeConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "DATETIME("
                + toStr(statement.getStatement(), assist, invokerList)
                + ")";
    }

    @Override
    protected String toString(ConvertTypeStatement.DecimalConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return "CAST(" + toStr(statement.getStatement(), assist, invokerList)
                + " AS NUMERIC)";
    }

    @Override
    protected String toString(ConvertTypeStatement.UsingConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw new AntlrException(
                "SQLite方言不支持CONVERT USING字符集转换"
        );
    }

    @Override
    protected String toString(IntervalStatement.YearIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw intervalOutsideDateFunction();
    }

    @Override
    protected String toString(IntervalStatement.QuarterIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw intervalOutsideDateFunction();
    }

    @Override
    protected String toString(IntervalStatement.MonthIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw intervalOutsideDateFunction();
    }

    @Override
    protected String toString(IntervalStatement.WeekIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw intervalOutsideDateFunction();
    }

    @Override
    protected String toString(IntervalStatement.DayIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw intervalOutsideDateFunction();
    }

    @Override
    protected String toString(IntervalStatement.HourIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw intervalOutsideDateFunction();
    }

    @Override
    protected String toString(IntervalStatement.MinuteIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw intervalOutsideDateFunction();
    }

    @Override
    protected String toString(IntervalStatement.SecondIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw intervalOutsideDateFunction();
    }

    @Override
    protected String toString(IntervalStatement.MysqlIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw new AntlrException(
                "SQLite方言不支持组合或微秒INTERVAL单位：" + statement.getUnit()
        );
    }

    private String sqliteDatePart(
            String format,
            FunctionStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return "CAST(STRFTIME('" + format + "',"
                + toStr(statement.getParamsStatement(), assist, invokerList)
                + ") AS INTEGER)";
    }

    private String sqliteDateModify(
            FunctionStatement statement,
            int direction,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        Statement[] columns = ((ListColumnStatement)
                statement.getParamsStatement()).getColumnList();
        SqliteInterval interval =
                sqliteInterval(columns[1], direction);
        Statement target = columns[0];
        if (interval.monthBased) {
            // 月份不能直接交给 SQLite 的 '+N month'，月末日期可能溢出到下个月。
            return sqliteMonthModify(target, interval, assist, invokerList);
        }
        if (interval.timeUnit) {
            return "DATETIME("
                    + toStr(target, assist, invokerList)
                    + ","
                    + intervalModifier(interval, assist, invokerList)
                    + ")";
        }
        return "(CASE WHEN LENGTH(CAST("
                + toStr(target, assist, invokerList)
                + " AS TEXT))<=10 THEN DATE("
                + toStr(target, assist, invokerList)
                + ","
                + intervalModifier(interval, assist, invokerList)
                + ") ELSE DATETIME("
                + toStr(target, assist, invokerList)
                + ","
                + intervalModifier(interval, assist, invokerList)
                + ") END)";
    }

    private String sqliteMonthModify(
            Statement target,
            SqliteInterval interval,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return "(CASE WHEN LENGTH(CAST("
                + toStr(target, assist, invokerList)
                + " AS TEXT))<=10 THEN "
                + sqliteMonthResult(target, interval, assist, invokerList)
                + " ELSE DATETIME("
                + sqliteMonthResult(target, interval, assist, invokerList)
                + "||SUBSTR(CAST("
                + toStr(target, assist, invokerList)
                + " AS TEXT),11)) END)";
    }

    private String sqliteMonthResult(
            Statement target,
            SqliteInterval interval,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return "DATE("
                + sqliteMonthStart(target, interval, assist, invokerList)
                + ",'+'||("
                + sqliteMonthDay(target, interval, assist, invokerList)
                + ")||' days')";
    }

    private String sqliteMonthDay(
            Statement target,
            SqliteInterval interval,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return "MIN(CAST(STRFTIME('%d',"
                + sqliteBaseDate(target, assist, invokerList)
                + ") AS INTEGER),CAST(STRFTIME('%d',"
                + sqliteMonthLastDay(target, interval, assist, invokerList)
                + ") AS INTEGER))-1";
    }

    private String sqliteMonthLastDay(
            Statement target,
            SqliteInterval interval,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return "DATE("
                + sqliteMonthStart(target, interval, assist, invokerList)
                + ",'+1 month','-1 day')";
    }

    private String sqliteMonthStart(
            Statement target,
            SqliteInterval interval,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return "DATE("
                + sqliteBaseDate(target, assist, invokerList)
                + ",'start of month',"
                + intervalModifier(interval, assist, invokerList)
                + ")";
    }

    private String sqliteBaseDate(
            Statement target,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return "DATE(" + toStr(target, assist, invokerList) + ")";
    }

    private SqliteInterval sqliteInterval(
            Statement statement,
            int direction
    ) throws AntlrException {
        if (!(statement instanceof IntervalStatement)) {
            throw new AntlrException(
                    "SQLite方言DATE_ADD或DATE_SUB需要INTERVAL参数"
            );
        }
        Statement value = ((IntervalStatement) statement).getStatement();
        if (statement instanceof IntervalStatement.YearIntervalStatement) {
            return SqliteInterval.month(value, direction * 12);
        }
        if (statement instanceof IntervalStatement.QuarterIntervalStatement) {
            return SqliteInterval.month(value, direction * 3);
        }
        if (statement instanceof IntervalStatement.MonthIntervalStatement) {
            return SqliteInterval.month(value, direction);
        }
        if (statement instanceof IntervalStatement.WeekIntervalStatement) {
            return SqliteInterval.day(value, direction * 7);
        }
        if (statement instanceof IntervalStatement.DayIntervalStatement) {
            return SqliteInterval.day(value, direction);
        }
        if (statement instanceof IntervalStatement.HourIntervalStatement) {
            return SqliteInterval.time(value, direction, "hours");
        }
        if (statement instanceof IntervalStatement.MinuteIntervalStatement) {
            return SqliteInterval.time(value, direction, "minutes");
        }
        if (statement instanceof IntervalStatement.SecondIntervalStatement) {
            return SqliteInterval.time(value, direction, "seconds");
        }
        if (statement instanceof IntervalStatement.MysqlIntervalStatement) {
            throw new AntlrException(
                    "SQLite方言不支持组合或微秒INTERVAL单位："
                            + ((IntervalStatement.MysqlIntervalStatement) statement)
                            .getUnit()
            );
        }
        throw new AntlrException("SQLite方言无法识别INTERVAL类型");
    }

    private String intervalModifier(
            SqliteInterval interval,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        String value = toStr(interval.value, assist, invokerList);
        String amount = interval.factor == 1
                ? "(" + value + ")"
                : "((" + value + ")*" + interval.factor + ")";
        return "CAST(" + amount + " AS TEXT)||' " + interval.unit + "'";
    }

    private String sqliteDateFormat(Statement statement)
            throws AntlrException {
        if (!(statement instanceof SymbolStatement.StrStatement)) {
            throw new AntlrException(
                    "SQLite方言无法无损翻译动态日期格式"
            );
        }
        String pattern =
                ((SymbolStatement.StrStatement) statement).getValue();
        StringBuilder result = new StringBuilder("'");
        for (int i = 0; i < pattern.length(); i++) {
            char c = pattern.charAt(i);
            if (c == '\'') {
                result.append("''");
                continue;
            }
            if (c != '%') {
                result.append(c);
                continue;
            }
            if (i + 1 >= pattern.length()) {
                throw invalidDateFormat(pattern);
            }
            char directive = pattern.charAt(++i);
            if (directive == '%') {
                result.append("%%");
                continue;
            }
            String mapped = dateFormatMap.get("%" + directive);
            if (mapped == null) {
                throw invalidDateFormat(pattern);
            }
            result.append(mapped);
        }
        return result.append("'").toString();
    }

    /*
     * SQLite 的 DDL 由动态类型系统与有限 ALTER TABLE 能力决定。类型统一映射到
     * INTEGER/TEXT/NUMERIC/BLOB 亲和类型；MySQL 自增列会改写成 SQLite 要求的
     * INTEGER PRIMARY KEY AUTOINCREMENT 形式。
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
    protected boolean ddlSupportsIfExists() {
        return true;
    }

    @Override
    protected boolean ddlSupportsDropIndexIfExists() {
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
    protected boolean ddlSupportsDropView() {
        return true;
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
    protected boolean ddlSupportsRenameColumn() {
        return true;
    }

    @Override
    protected boolean ddlSupportsRenameTable() {
        return true;
    }

    @Override
    protected boolean ddlSupportsMultipleDropTables() {
        return false;
    }

    @Override
    protected boolean ddlSupportsTruncate() {
        return false;
    }

    @Override
    protected boolean ddlSupportsModifyColumn() {
        return false;
    }

    @Override
    protected boolean ddlSupportsChangeColumn() {
        return false;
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
        return false;
    }

    @Override
    protected boolean ddlSupportsAddConstraint() {
        return false;
    }

    @Override
    protected boolean ddlSupportsDropConstraint() {
        return false;
    }

    @Override
    protected boolean ddlSupportsMultipleAlterActions() {
        return false;
    }

    @Override
    protected String ddlTypeName(String typeName) throws AntlrException {
        switch (typeName.toUpperCase(Locale.ROOT)) {
            case "TINYINT":
            case "SMALLINT":
            case "MEDIUMINT":
            case "INT":
            case "INTEGER":
            case "BIGINT":
            case "BOOLEAN":
            case "BOOL":
            case "YEAR":
                return "INTEGER";
            case "FLOAT":
            case "DOUBLE":
            case "DOUBLE PRECISION":
            case "REAL":
            case "DECIMAL":
            case "DEC":
            case "NUMERIC":
                return "NUMERIC";
            case "VARCHAR":
            case "CHAR":
            case "NVARCHAR":
            case "NCHAR":
            case "CHARACTER VARYING":
            case "TINYTEXT":
            case "TEXT":
            case "MEDIUMTEXT":
            case "LONGTEXT":
            case "DATE":
            case "DATETIME":
            case "TIMESTAMP":
            case "TIME":
            case "JSON":
                return "TEXT";
            case "BINARY":
            case "VARBINARY":
            case "TINYBLOB":
            case "BLOB":
            case "MEDIUMBLOB":
            case "LONGBLOB":
                return "BLOB";
            case "ENUM":
            case "SET":
            case "BIT":
                throw ddlUnsupported("列类型" + typeName);
            default:
                return typeName;
        }
    }

    @Override
    protected String ddlTypeSuffix(String typeName, String suffix) {
        switch (typeName.toUpperCase(Locale.ROOT)) {
            case "TINYINT":
            case "SMALLINT":
            case "MEDIUMINT":
            case "INT":
            case "INTEGER":
            case "BIGINT":
            case "BOOLEAN":
            case "BOOL":
            case "YEAR":
            case "VARCHAR":
            case "CHAR":
            case "NVARCHAR":
            case "NCHAR":
            case "CHARACTER VARYING":
            case "TINYTEXT":
            case "TEXT":
            case "MEDIUMTEXT":
            case "LONGTEXT":
            case "DATE":
            case "DATETIME":
            case "TIMESTAMP":
            case "TIME":
            case "JSON":
            case "BINARY":
            case "VARBINARY":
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
    protected String renderDdlGeneratedColumnModifier(
            DdlStatement.ColumnModifier modifier,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        return " GENERATED ALWAYS AS "
                + toStr(modifier.getExpression(), assist, invokerList)
                + (modifier.getStorage() == null
                ? ""
                : " " + modifier.getStorage());
    }

    @Override
    protected String renderColumn(
            DdlStatement statement,
            DdlStatement.ColumnDefinition column,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (!hasModifier(
                column,
                DdlStatement.ColumnModifier.Type.AUTO_INCREMENT
        )) {
            return super.renderColumn(statement, column, assist, invokerList);
        }
        int autoIncrementCount = 0;
        for (DdlStatement.ColumnDefinition item : statement.getColumns()) {
            if (hasModifier(
                    item,
                    DdlStatement.ColumnModifier.Type.AUTO_INCREMENT
            )) {
                autoIncrementCount++;
            }
        }
        if (autoIncrementCount > 1) {
            throw ddlUnsupported("多列AUTO_INCREMENT");
        }
        boolean inlinePrimaryKey = hasModifier(
                column,
                DdlStatement.ColumnModifier.Type.PRIMARY_KEY
        );
        if (!inlinePrimaryKey && !matchesTablePrimaryKey(statement, column)) {
            if (isInCompositePrimaryKey(statement, column)) {
                throw ddlUnsupported("包含AUTO_INCREMENT列的联合主键");
            }
            throw ddlUnsupported("未声明主键的AUTO_INCREMENT列");
        }
        String typeName = column.getTypeDefinition()
                .getName()
                .toUpperCase(Locale.ROOT);
        switch (typeName) {
            case "TINYINT":
            case "SMALLINT":
            case "MEDIUMINT":
            case "INT":
            case "INTEGER":
            case "BIGINT":
                break;
            default:
                throw ddlUnsupported("AUTO_INCREMENT列类型" + typeName);
        }
        StringBuilder builder = new StringBuilder();
        builder.append(toStr(column.getName(), assist, invokerList))
                .append(" INTEGER");
        for (DdlStatement.ColumnModifier modifier : column.getModifiers()) {
            if (modifier.getType()
                    == DdlStatement.ColumnModifier.Type.AUTO_INCREMENT
                    || modifier.getType()
                    == DdlStatement.ColumnModifier.Type.PRIMARY_KEY) {
                continue;
            }
            builder.append(renderDdlColumnModifier(
                    modifier,
                    column,
                    assist,
                    invokerList
            ));
        }
        builder.append(" PRIMARY KEY AUTOINCREMENT");
        return builder.toString();
    }

    @Override
    protected boolean ddlSkipConstraint(
            DdlStatement statement,
            DdlStatement.TableConstraint constraint
    ) {
        if (constraint.getType() != DdlStatement.TableConstraint.Type.PRIMARY_KEY
                || constraint.getColumns().size() != 1) {
            return false;
        }
        DdlStatement.IndexColumn primaryKeyColumn = constraint.getColumns().get(0);
        for (DdlStatement.ColumnDefinition column : statement.getColumns()) {
            if (hasModifier(
                    column,
                    DdlStatement.ColumnModifier.Type.AUTO_INCREMENT
            )
                    && !hasModifier(
                    column,
                    DdlStatement.ColumnModifier.Type.PRIMARY_KEY
            )
                    && sameName(primaryKeyColumn.getName(), column.getName())) {
                return true;
            }
        }
        return false;
    }

    @Override
    protected String renderAlterAction(
            DdlStatement.AlterAction action,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (action.getType() == DdlStatement.AlterAction.Type.ADD_COLUMN) {
            for (DdlStatement.ColumnModifier modifier
                    : action.getColumn().getModifiers()) {
                if (modifier.getType()
                        == DdlStatement.ColumnModifier.Type.AUTO_INCREMENT
                        || modifier.getType()
                        == DdlStatement.ColumnModifier.Type.PRIMARY_KEY
                        || modifier.getType()
                        == DdlStatement.ColumnModifier.Type.UNIQUE) {
                    throw ddlUnsupported(
                            "ALTER TABLE ADD COLUMN " + modifier.getType()
                    );
                }
            }
        }
        return super.renderAlterAction(action, assist, invokerList);
    }

    private boolean matchesTablePrimaryKey(
            DdlStatement statement,
            DdlStatement.ColumnDefinition column
    ) {
        for (DdlStatement.TableConstraint constraint : statement.getConstraints()) {
            if (constraint.getType()
                    == DdlStatement.TableConstraint.Type.PRIMARY_KEY
                    && constraint.getColumns().size() == 1
                    && sameName(
                    constraint.getColumns().get(0).getName(),
                    column.getName()
            )) {
                return true;
            }
        }
        return false;
    }

    private boolean isInCompositePrimaryKey(
            DdlStatement statement,
            DdlStatement.ColumnDefinition column
    ) {
        for (DdlStatement.TableConstraint constraint : statement.getConstraints()) {
            if (constraint.getType() != DdlStatement.TableConstraint.Type.PRIMARY_KEY) {
                continue;
            }
            for (DdlStatement.IndexColumn indexColumn : constraint.getColumns()) {
                if (sameName(indexColumn.getName(), column.getName())) {
                    return true;
                }
            }
        }
        return false;
    }

    private boolean hasModifier(
            DdlStatement.ColumnDefinition column,
            DdlStatement.ColumnModifier.Type expected
    ) {
        for (DdlStatement.ColumnModifier modifier : column.getModifiers()) {
            if (modifier.getType() == expected) {
                return true;
            }
        }
        return false;
    }

    private boolean sameName(Statement left, Statement right) {
        if (!(left instanceof SymbolStatement)
                || !(right instanceof SymbolStatement)) {
            return false;
        }
        return ((SymbolStatement) left).getValue()
                .equalsIgnoreCase(((SymbolStatement) right).getValue());
    }

    private AntlrException invalidDateFormat(String pattern) {
        return new AntlrException(
                "SQLite方言无法无损翻译日期格式：" + pattern
        );
    }

    private AntlrException intervalOutsideDateFunction() {
        return new AntlrException(
                "SQLite方言仅在DATE_ADD和DATE_SUB中支持INTERVAL"
        );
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

    /**
     * SQLite 日期修改使用的规范化 INTERVAL 描述。
     * 将 MySQL interval 类型转换为时间单位、倍率和目标 SQLite 修饰符单位。
     */
    private static final class SqliteInterval {
        private final Statement value;
        private final int factor;
        private final String unit;
        private final boolean monthBased;
        private final boolean timeUnit;

        private SqliteInterval(
                Statement value,
                int factor,
                String unit,
                boolean monthBased,
                boolean timeUnit
        ) {
            this.value = value;
            this.factor = factor;
            this.unit = unit;
            this.monthBased = monthBased;
            this.timeUnit = timeUnit;
        }

        private static SqliteInterval month(Statement value, int factor) {
            return new SqliteInterval(
                    value,
                    factor,
                    "months",
                    true,
                    false
            );
        }

        private static SqliteInterval day(Statement value, int factor) {
            return new SqliteInterval(
                    value,
                    factor,
                    "days",
                    false,
                    false
            );
        }

        private static SqliteInterval time(
                Statement value,
                int factor,
                String unit
        ) {
            return new SqliteInterval(value, factor, unit, false, true);
        }
    }
}
