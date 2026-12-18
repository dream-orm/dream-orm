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
 * MySQL 方言。
 * 保留解析后的 MySQL 专属语法，并作为 Doris、StarRocks 等 MySQL 兼容方言的基础实现。
 */
public class ToMySQL extends ToPubSQL {
    private final Map<String, String> replaceMap = new HashMap<>();

    public ToMySQL() {
        replaceMap.put("YYYY", "%Y");
        replaceMap.put("yyyy", "%Y");
        replaceMap.put("YY", "%y");
        replaceMap.put("yy", "%y");
        replaceMap.put("MM", "%m");
        replaceMap.put("mm", "%m");
        replaceMap.put("DD", "%d");
        replaceMap.put("dd", "%d");
        replaceMap.put("HH24", "%H");
        replaceMap.put("hh24", "%H");
        replaceMap.put("HH", "%h");
        replaceMap.put("hh", "%h");
        replaceMap.put("MI", "%i");
        replaceMap.put("mi", "%i");
        replaceMap.put("SS", "%s");
        replaceMap.put("ss", "%s");
        replaceMap.put("DDD", "%j");
        replaceMap.put("ddd", "%j");
    }

    @Override
    protected void checkInsertStatement(InsertStatement statement)
            throws AntlrException {
    }

    @Override
    protected void checkReplaceStatement(ReplaceIntoStatement statement)
            throws AntlrException {
    }

    @Override
    protected void checkUpdateStatement(UpdateStatement statement)
            throws AntlrException {
    }

    @Override
    protected void checkDeleteStatement(DeleteStatement statement)
            throws AntlrException {
    }

    @Override
    protected void checkSelectStatement(SelectStatement statement)
            throws AntlrException {
    }

    @Override
    protected void checkStraightJoin() throws AntlrException {
    }

    @Override
    protected boolean supportsNaturalJoin() {
        return true;
    }

    @Override
    protected boolean supportsJoinUsing() {
        return true;
    }

    @Override
    protected void checkWithRollup() throws AntlrException {
    }

    @Override
    protected void checkNamedWindows() throws AntlrException {
    }

    @Override
    protected void checkRecursiveWith() throws AntlrException {
    }

    @Override
    protected void checkFullTextMatch() throws AntlrException {
    }

    @Override
    protected void checkLateral() throws AntlrException {
    }

    @Override
    protected void checkJsonTable(String functionName)
            throws AntlrException {
    }

    @Override
    protected void checkTablePartition() throws AntlrException {
    }

    @Override
    protected void checkValuesTableConstructor() throws AntlrException {
    }

    @Override
    protected void checkSelectInto() throws AntlrException {
    }

    @Override
    protected void checkLoadData() throws AntlrException {
    }

    @Override
    protected void checkForUpdateStatement(ForUpdateStatement statement)
            throws AntlrException {
    }

    @Override
    protected void checkMysqlOperator(String operator)
            throws AntlrException {
    }

    @Override
    protected void checkHint(Statement hint) throws AntlrException {
    }

    @Override
    protected String toString(FunctionStatement.ToCharStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        if (columnList.length > 1) {
            String pattern = AntlrUtil.replace(toStr(columnList[1], assist, invokerList), replaceMap);
            return "DATE_FORMAT(" + toStr(columnList[0], assist, invokerList) + "," + pattern + ")";
        } else {
            return "CONVERT(" + toStr(columnList[0], assist, invokerList) + ",CHAR)";
        }
    }

    @Override
    protected String toString(FunctionStatement.ToNumberStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        return "CONVERT(" + toStr(columnList[0], assist, invokerList) + ",DECIMAL)";
    }

    @Override
    protected String toString(FunctionStatement.ToDateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        String pattern = AntlrUtil.replace(toStr(columnList[1], assist, invokerList), replaceMap);
        return "STR_TO_DATE(" + toStr(columnList[0], assist, invokerList) + "," + pattern + ")";
    }

    @Override
    protected String toString(FunctionStatement.ToTimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement[] columnList = ((ListColumnStatement) statement.getParamsStatement()).getColumnList();
        String pattern = AntlrUtil.replace(toStr(columnList[1], assist, invokerList), replaceMap);
        return "STR_TO_DATE(" + toStr(columnList[0], assist, invokerList) + "," + pattern + ")";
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
    protected boolean ddlStandardSupported() {
        return true;
    }

    @Override
    protected boolean ddlDropIndexUsesOnTable() {
        return true;
    }

    @Override
    protected boolean ddlSupportsDropIndexIfExists() {
        return false;
    }

    @Override
    protected boolean ddlSupportsCreateDatabaseIfNotExists() {
        return true;
    }

    @Override
    protected boolean ddlMysqlExtensions() {
        return true;
    }
}
