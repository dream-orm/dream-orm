package com.dream.antlr.sql;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.*;

import java.util.List;

/**
 * Apache Doris 方言。
 * 复用 MySQL 协议与查询语法，同时独立声明 Doris 不支持或无事务保证的能力边界。
 * StarRocks 与 Doris 是不同产品，二者同级继承 {@link ToMySQL}，不互相继承。
 */
public class ToDoris extends ToMySQL {
    /*
     * Doris 的分析表建表依赖数据模型、KEY 和 DISTRIBUTED BY 等专属子句，
     * 不能从 MySQL 建表语句安全推导；仅保留语义明确的库级操作、删表和截断。
     */
    @Override
    protected boolean ddlMysqlExtensions() {
        return false;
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
    protected boolean ddlSupportsCreateTable() {
        return false;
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
    protected boolean ddlSupportsAlterTable() {
        return false;
    }

    @Override
    protected boolean ddlSupportsCreateIndex() {
        return false;
    }

    @Override
    protected boolean ddlSupportsDropIndex() {
        return false;
    }

    @Override
    protected boolean ddlSupportsMultipleDropTables() {
        return false;
    }

    @Override
    protected boolean ddlSupportsCascade() {
        return false;
    }

    @Override
    protected boolean ddlSupportsTemporaryCreateTable() {
        return false;
    }

    @Override
    protected boolean ddlSupportsTemporaryDropTable() {
        return false;
    }

    @Override
    protected boolean supportsNaturalJoin() {
        return false;
    }

    @Override
    protected boolean supportsJoinUsing() {
        return false;
    }

    @Override
    protected void checkInsertStatement(InsertStatement statement)
            throws AntlrException {
        if (statement.getUpsert() != null) {
            throw unsupported("ON DUPLICATE KEY UPDATE");
        }
        if (statement.isIgnore()) {
            throw unsupported("INSERT IGNORE");
        }
        if (statement.getHint() != null
                || statement.getPriority() != null
                || statement.getSetStatement() != null
                || statement.getRowAlias() != null) {
            throw unsupported("MySQL INSERT修饰符、SET或行别名");
        }
    }

    @Override
    protected void checkReplaceStatement(ReplaceIntoStatement statement)
            throws AntlrException {
        throw unsupported("REPLACE INTO");
    }

    @Override
    protected void checkUpdateStatement(UpdateStatement statement)
            throws AntlrException {
        if (statement.getHint() != null
                || statement.isLowPriority()
                || statement.isIgnore()
                || statement.getJoinList() != null
                || statement.getOrder() != null
                || statement.getLimit() != null) {
            throw unsupported("MySQL UPDATE扩展");
        }
    }

    @Override
    protected void checkDeleteStatement(DeleteStatement statement)
            throws AntlrException {
        if (statement.getHint() != null
                || statement.isLowPriority()
                || statement.isQuick()
                || statement.isIgnore()
                || statement.getTargetList() != null
                || statement.getOrder() != null
                || statement.getLimit() != null) {
            throw unsupported("MySQL DELETE扩展");
        }
    }

    @Override
    protected void checkSelectStatement(SelectStatement statement)
            throws AntlrException {
        if (statement.getHint() != null) {
            throw unsupported("MySQL optimizer hint");
        }
        if (!statement.getModifiers().isEmpty()) {
            throw unsupported("MySQL SELECT修饰符");
        }
    }

    @Override
    protected void checkHint(Statement hint) throws AntlrException {
        if (hint != null) {
            throw unsupported("MySQL optimizer hint");
        }
    }

    @Override
    protected void checkMysqlOperator(String operator)
            throws AntlrException {
        if (!"<=>".equals(operator)
                && !"DIV".equals(operator)
                && !"REGEXP".equals(operator)) {
            throw unsupported("MySQL运算符" + operator);
        }
    }

    @Override
    protected void checkNamedWindows() throws AntlrException {
        throw unsupported("WINDOW命名窗口");
    }

    @Override
    protected void checkWindowGroups() throws AntlrException {
        throw unsupported("GROUPS窗口帧");
    }

    @Override
    protected void checkRecursiveWith() throws AntlrException {
        throw unsupported("WITH RECURSIVE");
    }

    @Override
    protected void checkFullTextMatch() throws AntlrException {
        throw unsupported("MATCH AGAINST");
    }

    @Override
    protected void checkLateral() throws AntlrException {
        throw unsupported("LATERAL派生表");
    }

    @Override
    protected void checkJsonTable(String functionName)
            throws AntlrException {
        throw unsupported(functionName);
    }

    @Override
    protected void checkTablePartition() throws AntlrException {
        throw unsupported("MySQL PARTITION表选择");
    }

    @Override
    protected void checkValuesTableConstructor()
            throws AntlrException {
        throw unsupported("VALUES ROW表构造器");
    }

    @Override
    protected void checkSelectInto() throws AntlrException {
        throw unsupported("SELECT INTO");
    }

    @Override
    protected void checkLoadData() throws AntlrException {
        throw unsupported("LOAD DATA INFILE");
    }

    @Override
    protected void checkWithRollup() throws AntlrException {
        throw unsupported("WITH ROLLUP");
    }

    @Override
    protected void checkStraightJoin() throws AntlrException {
        throw unsupported("STRAIGHT_JOIN");
    }

    @Override
    protected void checkForUpdateStatement(ForUpdateStatement statement)
            throws AntlrException {
        throw unsupported("SELECT锁定子句");
    }

    @Override
    protected String toString(
            FunctionStatement.GroupConcatStatement statement,
            Assist assist,
            List<Invoker> invokerList
    ) throws AntlrException {
        if (statement.getOrder() != null) {
            throw unsupported("GROUP_CONCAT ORDER BY");
        }
        StringBuilder builder = new StringBuilder("GROUP_CONCAT(");
        if (statement.isDistinct()) {
            builder.append("DISTINCT ");
        }
        builder.append(toStr(
                statement.getParamsStatement(),
                assist,
                invokerList
        ));
        if (statement.getSeparator() != null) {
            builder.append(",")
                    .append(toStr(
                            statement.getSeparator(),
                            assist,
                            invokerList
                    ));
        }
        return builder.append(")").toString();
    }

    private AntlrException unsupported(String feature) {
        return new AntlrException(
                getName() + "方言不支持" + feature
        );
    }
}
