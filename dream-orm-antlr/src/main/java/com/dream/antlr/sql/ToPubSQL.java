package com.dream.antlr.sql;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.*;

import java.util.ArrayList;
import java.util.List;

/**
 * 非 MySQL 专用语法的公共方言基类。
 * 无法无损转换的能力会通过 {@code check*} 方法在渲染前明确拒绝，避免输出目标库无法执行的 SQL。
 */
public abstract class ToPubSQL extends ToNativeSQL {

    protected void checkInsertStatement(InsertStatement statement) throws AntlrException {
        if (statement.getUpsert() != null) {
            throw new AntlrException(
                    getName() + "方言不支持MySQL的ON DUPLICATE KEY UPDATE语义"
            );
        }
        if ((statement.getHint() != null
                || statement.getPriority() != null
                || statement.getSetStatement() != null
                || statement.getRowAlias() != null)) {
            throw new AntlrException(
                    getName() + "方言不支持MySQL的INSERT修饰符、SET或行别名语法"
            );
        }
    }

    @Override
    protected String before(Statement statement) {
        return statement.getQuickValue();
    }

    @Override
    protected void after(Statement statement, String sql) {
        // 为可缓存的 AST 保存最终 SQL，后续 before 阶段可直接返回该结果。
        if (statement.isNeedCache()) {
            statement.setQuickValue(sql);
        }
    }

    @Override
    protected String toString(AliasStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Statement alias = statement.getAlias();
        // SQL 字符串字面量不是各数据库通用的别名形式，统一转成标识符再交给目标方言引用。
        if (alias instanceof SymbolStatement.StrStatement) {
            alias = new SymbolStatement.SingleMarkStatement(((SymbolStatement.StrStatement) alias).getValue());
        }
        return toStr(statement.getColumn(), assist, invokerList)
                + (statement.isShowAlias() ? " AS " : " ")
                + toStr(alias, assist, invokerList)
                + (statement.getColumns() != null
                ? toStr(statement.getColumns(), assist, invokerList)
                : "");
    }

    @Override
    protected String toString(InvokerStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        Invoker invoker = assist.getInvoker(statement.getFunction());
        if (invokerList == null) {
            invokerList = new ArrayList<>();
        }
        return invoker.invoke(statement, assist, this, invokerList);
    }

    @Override
    protected String toString(MyFunctionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        return statement.toString(this, assist, invokerList);
    }

    @Override
    protected String toString(InsertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkInsertStatement(statement);
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(OverStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        WindowSpecificationStatement specification = statement.getSpecification();
        // 先按语法结构检查能力，再进入具体方言，确保拒绝发生在错误 SQL 被输出之前。
        if ((statement.getWindowName() != null
                || (specification != null
                && specification.getBaseWindowName() != null))) {
            checkNamedWindows();
        }
        if (specification != null
                && specification.getFrameStatement() instanceof WindowFrameStatement) {
            WindowFrameStatement frameStatement =
                    (WindowFrameStatement) specification.getFrameStatement();
            if (frameStatement.getUnit() == WindowFrameStatement.Unit.GROUPS) {
                checkWindowGroups();
            }
        }
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(WindowStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkNamedWindows();
        return super.toString(statement, assist, invokerList);
    }

    protected void checkNamedWindows() throws AntlrException {
        throw new AntlrException(getName() + "方言不支持命名窗口");
    }

    protected void checkWindowGroups() throws AntlrException {
        throw new AntlrException(getName() + "方言不支持GROUPS窗口帧");
    }

    @Override
    protected String toString(WithStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (statement.isRecursive()) {
            checkRecursiveWith();
        }
        return super.toString(statement, assist, invokerList);
    }

    protected void checkRecursiveWith() throws AntlrException {
        throw new AntlrException(
                getName() + "方言不支持无损翻译WITH RECURSIVE"
        );
    }

    @Override
    protected String toString(MatchStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkFullTextMatch();
        return super.toString(statement, assist, invokerList);
    }

    protected void checkFullTextMatch() throws AntlrException {
        throw new AntlrException(getName() + "方言无法无损翻译MySQL MATCH AGAINST");
    }

    @Override
    protected String toString(LateralStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkLateral();
        return super.toString(statement, assist, invokerList);
    }

    protected void checkLateral() throws AntlrException {
        throw new AntlrException(getName() + "方言不支持LATERAL派生表");
    }

    @Override
    protected String toString(JsonTableStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkJsonTable("JSON_TABLE");
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(JsonValueStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkJsonTable("JSON_VALUE");
        return super.toString(statement, assist, invokerList);
    }

    protected void checkJsonTable(String functionName) throws AntlrException {
        throw new AntlrException(
                getName() + "方言不支持无损翻译" + functionName
        );
    }

    @Override
    protected String toString(TablePartitionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkTablePartition();
        return super.toString(statement, assist, invokerList);
    }

    protected void checkTablePartition() throws AntlrException {
        throw new AntlrException(getName() + "方言不支持MySQL PARTITION表选择");
    }

    @Override
    protected String toString(ValuesTableStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkValuesTableConstructor();
        return super.toString(statement, assist, invokerList);
    }

    protected void checkValuesTableConstructor() throws AntlrException {
        throw new AntlrException(
                getName() + "方言不支持无损翻译VALUES ROW表构造器"
        );
    }

    @Override
    protected String toString(SelectIntoStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkSelectInto();
        return super.toString(statement, assist, invokerList);
    }

    protected void checkSelectInto() throws AntlrException {
        throw new AntlrException(getName() + "方言不支持无损翻译SELECT INTO");
    }

    protected AntlrException unsupportedJsonFunction(String functionName) {
        return new AntlrException(getName() + "方言不支持无损翻译" + functionName + "函数");
    }

    protected void checkMysqlOperator(String operator) throws AntlrException {
        throw new AntlrException(getName() + "方言不支持无损翻译MySQL运算符" + operator);
    }

    protected void checkHint(Statement hint) throws AntlrException {
        if (hint != null) {
            throw new AntlrException(getName() + "方言不支持MySQL优化器提示");
        }
    }

    protected void checkReplaceStatement(ReplaceIntoStatement statement)
            throws AntlrException {
        throw new AntlrException(
                getName() + "方言不支持无损翻译REPLACE INTO"
        );
    }

    protected void checkUpdateStatement(UpdateStatement statement) throws AntlrException {
        if ((statement.getHint() != null
                || statement.isLowPriority()
                || statement.isIgnore()
                || statement.getJoinList() != null
                || statement.getOrder() != null
                || statement.getLimit() != null)) {
            throw new AntlrException(
                    getName() + "方言不支持MySQL的UPDATE JOIN/ORDER BY/LIMIT"
            );
        }
    }

    protected void checkDeleteStatement(DeleteStatement statement) throws AntlrException {
        if ((statement.getHint() != null
                || statement.isLowPriority()
                || statement.isQuick()
                || statement.isIgnore()
                || statement.getTargetList() != null
                || statement.getOrder() != null
                || statement.getLimit() != null)) {
            throw new AntlrException(
                    getName() + "方言不支持MySQL的多表DELETE/ORDER BY/LIMIT"
            );
        }
    }

    @Override
    protected String toString(GroupStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (statement.isRollup()) {
            checkWithRollup();
        }
        return super.toString(statement, assist, invokerList);
    }

    protected void checkWithRollup() throws AntlrException {
        throw new AntlrException(getName() + "方言不支持无损翻译WITH ROLLUP");
    }

    @Override
    protected String toString(UpdateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkUpdateStatement(statement);
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(DeleteStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkDeleteStatement(statement);
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(SelectStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkSelectStatement(statement);
        return super.toString(statement, assist, invokerList);
    }

    protected void checkSelectStatement(SelectStatement statement)
            throws AntlrException {
        checkHint(statement.getHint());
        if (!statement.getModifiers().isEmpty()) {
            throw new AntlrException(
                    getName() + "方言不支持MySQL的SELECT修饰符"
            );
        }
    }

    @Override
    protected String toString(JoinStatement.InnerJoinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (statement.isStraightJoin()) {
            checkStraightJoin();
        }
        checkJoinStatement(statement);
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(JoinStatement.LeftJoinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkJoinStatement(statement);
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(JoinStatement.RightJoinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkJoinStatement(statement);
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(JoinStatement.FullJoinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkJoinStatement(statement);
        return super.toString(statement, assist, invokerList);
    }

    /**
     * 检查目标方言是否支持当前连接扩展。
     */
    protected void checkJoinStatement(JoinStatement statement) throws AntlrException {
        if (statement.isNatural()) {
            if (!supportsNaturalJoin()) {
                throw new AntlrException(getName() + "方言不支持NATURAL JOIN");
            }
            if (statement instanceof JoinStatement.FullJoinStatement
                    && !supportsNaturalFullJoin()) {
                throw new AntlrException(getName() + "方言不支持NATURAL FULL JOIN");
            }
        }
        if (statement.getUsing() != null && !supportsJoinUsing()) {
            throw new AntlrException(getName() + "方言不支持JOIN USING");
        }
    }

    protected boolean supportsNaturalJoin() {
        return false;
    }

    protected boolean supportsNaturalFullJoin() {
        return false;
    }

    protected boolean supportsJoinUsing() {
        return false;
    }

    protected void checkStraightJoin() throws AntlrException {
        throw new AntlrException(
                getName() + "方言不支持MySQL STRAIGHT_JOIN"
        );
    }

    @Override
    protected String toString(ReplaceIntoStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkReplaceStatement(statement);
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(LoadDataStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkLoadData();
        return super.toString(statement, assist, invokerList);
    }

    protected void checkLoadData() throws AntlrException {
        throw new AntlrException(
                getName() + "方言不支持MySQL LOAD DATA INFILE"
        );
    }

    @Override
    protected String toString(ForUpdateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkForUpdateStatement(statement);
        return super.toString(statement, assist, invokerList);
    }

    protected void checkForUpdateStatement(ForUpdateStatement statement)
            throws AntlrException {
        if (statement.isShare()) {
            throw new AntlrException(getName() + "方言不支持FOR SHARE");
        }
        if (statement.isSkipLocked()) {
            throw new AntlrException(getName() + "方言不支持SKIP LOCKED");
        }
        if (statement.getOfList() != null) {
            throw new AntlrException(getName() + "方言不支持FOR UPDATE OF table语法");
        }
    }

    @Override
    protected String toString(OperStatement.DIVStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkMysqlOperator("DIV");
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(OperStatement.NullSafeEqStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkMysqlOperator("<=>");
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(OperStatement.RegExpStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkMysqlOperator("REGEXP");
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(OperStatement.SoundsLikeStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkMysqlOperator("SOUNDS LIKE");
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(OperStatement.MemberOfStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkMysqlOperator("MEMBER OF");
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(OperStatement.XORStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkMysqlOperator("XOR");
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(OperStatement.JsonExtractOperatorStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkMysqlOperator("->");
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(OperStatement.JsonUnquoteOperatorStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkMysqlOperator("->>");
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(CastTypeStatement.JsonCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkMysqlOperator("CAST AS JSON");
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(BinaryStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkMysqlOperator("BINARY");
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(CollateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkMysqlOperator("COLLATE");
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(LiteralStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkMysqlOperator("字面量" + statement.getValue());
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(ConvertTypeStatement.UsingConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkMysqlOperator("CONVERT USING");
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(IntervalStatement.MysqlIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        checkMysqlOperator("INTERVAL " + statement.getUnit());
        return super.toString(statement, assist, invokerList);
    }

    @Override
    protected String toString(FunctionStatement.JsonExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw unsupportedJsonFunction("JSON_EXTRACT");
    }

    @Override
    protected String toString(FunctionStatement.JsonUnquoteStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw unsupportedJsonFunction("JSON_UNQUOTE");
    }

    @Override
    protected String toString(FunctionStatement.JsonObjectStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw unsupportedJsonFunction("JSON_OBJECT");
    }

    @Override
    protected String toString(FunctionStatement.JsonArrayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw unsupportedJsonFunction("JSON_ARRAY");
    }

    @Override
    protected String toString(FunctionStatement.JsonArrayAggStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        throw unsupportedJsonFunction("JSON_ARRAYAGG");
    }

    @Override
    protected boolean ddlStandardSupported() {
        return false;
    }

    @Override
    protected boolean ddlMysqlExtensions() {
        return false;
    }

    @Override
    protected boolean ddlSupportsIfNotExists() {
        return ddlMysqlExtensions();
    }

    @Override
    protected boolean ddlSupportsCreateDatabaseIfNotExists() {
        return false;
    }

    @Override
    protected boolean ddlSupportsIfExists() {
        return ddlMysqlExtensions();
    }

    @Override
    protected boolean ddlSupportsDropIndexIfExists() {
        return false;
    }

    @Override
    protected boolean ddlSupportsCascade() {
        return ddlMysqlExtensions();
    }

    @Override
    protected boolean ddlSupportsCreateIndexIfNotExists() {
        return false;
    }

    @Override
    protected boolean ddlDropIndexUsesOnTable() {
        return false;
    }

    @Override
    protected boolean ddlSupportsRenameColumn() {
        return ddlMysqlExtensions();
    }

    @Override
    protected boolean ddlSupportsRenameTable() {
        return ddlMysqlExtensions();
    }

    @Override
    protected boolean ddlSupportsMultipleDropTables() {
        return ddlMysqlExtensions();
    }

    @Override
    protected boolean ddlSupportsDatabaseDdl() {
        return ddlMysqlExtensions();
    }

    @Override
    protected boolean ddlSupportsModifyColumn() {
        return ddlMysqlExtensions();
    }

    @Override
    protected boolean ddlSupportsChangeColumn() {
        return ddlMysqlExtensions();
    }

    @Override
    protected boolean ddlSupportsAlterDropIndex() {
        return ddlMysqlExtensions();
    }

    @Override
    protected boolean ddlSupportsDropPrimaryKey() {
        return ddlMysqlExtensions();
    }

    @Override
    protected boolean ddlSupportsDropForeignKey() {
        return ddlMysqlExtensions();
    }

    @Override
    protected String ddlAutoIncrementClause() throws AntlrException {
        if (ddlMysqlExtensions()) {
            return " AUTO_INCREMENT";
        }
        throw ddlUnsupported("AUTO_INCREMENT");
    }
}
