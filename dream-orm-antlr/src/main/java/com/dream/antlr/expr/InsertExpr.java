package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.*;

import java.util.Locale;

/**
 * INSERT 语句解析器。
 * 覆盖 MySQL 修饰符、分区、VALUES/VALUE、SET、SELECT、行别名和 ON DUPLICATE KEY UPDATE。
 */
public class InsertExpr extends HelperExpr {
    private final InsertStatement insertStatement = new InsertStatement();

    public InsertExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        this(exprReader, () -> new SymbolExpr(exprReader, myFunctionFactory), myFunctionFactory);
    }

    public InsertExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
        super(exprReader, helper, myFunctionFactory);
        setExprTypes(ExprType.INSERT);
    }

    @Override
    protected Statement exprInsert(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo current = exprReader.getLastInfo();
        if (current != null && current.getExprType() == ExprType.HINT) {
            insertStatement.setHint(new HintStatement(current.getInfo()));
            push();
            current = exprReader.getLastInfo();
        }
        if (isPriority(current)) {
            insertStatement.setPriority(
                    current.getInfo().toUpperCase(Locale.ROOT)
            );
            push();
        }
        setExprTypes(ExprType.IGNORE, ExprType.INTO, ExprType.MY_FUNCTION, ExprType.HELP);
        return expr();
    }

    private boolean isPriority(ExprInfo exprInfo) {
        if (exprInfo == null) {
            return false;
        }
        ExprType type = exprInfo.getExprType();
        return type == ExprType.LOW_PRIORITY
                || type == ExprType.DELAYED
                || type == ExprType.HIGH_PRIORITY;
    }

    @Override
    protected Statement exprIgnore(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(ExprType.INTO, ExprType.MY_FUNCTION, ExprType.HELP);
        insertStatement.setIgnore(true);
        return expr();
    }

    @Override
    protected Statement exprInto(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(ExprType.MY_FUNCTION, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprMyFunction(ExprInfo exprInfo) throws AntlrException {
        // 无括号的 VALUE 可能被词法器识别为函数名，表名存在时需回退为 VALUES 简写。
        if (insertStatement.getTable() != null
                && "VALUE".equalsIgnoreCase(exprInfo.getInfo())) {
            ValuesExpr valuesExpr =
                    new ValuesExpr(exprReader, myFunctionFactory);
            insertStatement.setValues(valuesExpr.expr());
            setExprTypes(ExprType.AS, ExprType.ON, ExprType.NIL);
            return expr();
        }
        push();
        insertStatement.setTable(new SymbolStatement.LetterStatement(exprInfo.getInfo()));
        setExprTypes(ExprType.LBRACE);
        return expr();
    }

    @Override
    protected Statement exprLBrace(ExprInfo exprInfo) throws AntlrException {
        BraceExpr braceExpr = new BraceExpr(exprReader, myFunctionFactory);
        Statement statement = braceExpr.expr();
        insertStatement.setColumns(statement);
        setExprTypes(
                ExprType.VALUES,
                ExprType.SELECT,
                ExprType.LETTER,
                ExprType.MY_FUNCTION
        );
        return expr();
    }

    @Override
    protected Statement exprValues(ExprInfo exprInfo) throws AntlrException {
        ValuesExpr valuesExpr = new ValuesExpr(exprReader, myFunctionFactory);
        insertStatement.setValues(valuesExpr.expr());
        setExprTypes(ExprType.AS, ExprType.ON, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLetter(ExprInfo exprInfo) throws AntlrException {
        if (!"VALUE".equalsIgnoreCase(exprInfo.getInfo())) {
            throw syntaxError("此处需要VALUES、VALUE或SELECT", exprInfo);
        }
        ValuesExpr valuesExpr = new ValuesExpr(exprReader, myFunctionFactory);
        insertStatement.setValues(valuesExpr.expr());
        setExprTypes(ExprType.AS, ExprType.ON, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprAs(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo aliasInfo = exprReader.getLastInfo();
        if (aliasInfo == null) {
            throw syntaxError("AS之后需要行别名", exprInfo);
        }
        Statement alias;
        if (aliasInfo.getExprType() == ExprType.SINGLE_MARK) {
            alias = new SymbolStatement.SingleMarkStatement(aliasInfo.getInfo());
        } else if (aliasInfo.getExprType() == ExprType.LETTER
                || aliasInfo.getExprType() == ExprType.MY_FUNCTION) {
            alias = new SymbolStatement.LetterStatement(aliasInfo.getInfo());
        } else {
            throw syntaxError("AS之后需要合法行别名", aliasInfo);
        }
        push();
        InsertStatement.RowAliasStatement rowAlias =
                new InsertStatement.RowAliasStatement();
        rowAlias.setAlias(alias);
        ExprInfo afterAlias = exprReader.getLastInfo();
        if (afterAlias != null && afterAlias.getExprType() == ExprType.LBRACE) {
            rowAlias.setColumns(
                    new BraceExpr(exprReader, myFunctionFactory).expr()
            );
        }
        insertStatement.setRowAlias(rowAlias);
        setExprTypes(ExprType.ON, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprSet(ExprInfo exprInfo) throws AntlrException {
        push();
        ListColumnStatement assignments = (ListColumnStatement) new ListColumnExpr(
                exprReader,
                new ExprInfo(ExprType.COMMA, ","),
                myFunctionFactory
        ).expr();
        if (assignments.getColumnList().length == 0) {
            throw syntaxError("INSERT SET之后需要赋值", exprReader.getLastInfo());
        }
        insertStatement.setSetStatement(assignments);
        setExprTypes(ExprType.AS, ExprType.ON, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprOn(ExprInfo exprInfo) throws AntlrException {
        OnDuplicateKeyUpdateExpr onDuplicateKeyUpdateExpr =
                new OnDuplicateKeyUpdateExpr(exprReader, myFunctionFactory);
        insertStatement.setUpsert(onDuplicateKeyUpdateExpr.expr());
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprPartition(ExprInfo exprInfo) throws AntlrException {
        push();
        TablePartitionStatement tablePartitionStatement =
                new TablePartitionStatement();
        tablePartitionStatement.setTable(insertStatement.getTable());
        tablePartitionStatement.setPartitions(
                new BraceExpr(exprReader, myFunctionFactory).expr()
        );
        insertStatement.setTable(tablePartitionStatement);
        setExprTypes(
                ExprType.LBRACE,
                ExprType.VALUES,
                ExprType.SET,
                ExprType.SELECT,
                ExprType.LETTER,
                ExprType.MY_FUNCTION
        );
        return expr();
    }

    @Override
    protected Statement exprSelect(ExprInfo exprInfo) throws AntlrException {
        QueryExpr queryExpr = new QueryExpr(exprReader, myFunctionFactory);
        Statement statement = queryExpr.expr();
        insertStatement.setValues(statement);
        setExprTypes(ExprType.ON, ExprType.NIL);
        return expr();
    }

    @Override
    public Statement nil() {
        return insertStatement;
    }

    @Override
    protected Statement exprHelp(Statement statement) throws AntlrException {
        insertStatement.setTable(statement);
        setExprTypes(
                ExprType.LBRACE,
                ExprType.PARTITION,
                ExprType.VALUES,
                ExprType.SET,
                ExprType.SELECT,
                ExprType.LETTER,
                ExprType.MY_FUNCTION
        );
        return expr();
    }

    private AntlrException syntaxError(String message, ExprInfo exprInfo) {
        return new AntlrException(
                AntlrException.format(
                        "SQL语法错误：" + message,
                        exprReader.getSource(),
                        exprInfo.getStart()
                ),
                exprReader.getSource(),
                exprInfo.getStart()
        );
    }

    /**
     * INSERT VALUES/VALUE 子句解析器。
     * 支持一行或多行括号值列表，并为每一行生成 VALUES AST。
     */
    public static class ValuesExpr extends HelperExpr {
        private final InsertStatement.ValuesStatement valuesStatement = new InsertStatement.ValuesStatement();

        public ValuesExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
            this(exprReader, () -> new ListColumnExpr(exprReader, () -> new BraceExpr(exprReader, myFunctionFactory), new ExprInfo(ExprType.COMMA, ","), myFunctionFactory), myFunctionFactory);
        }

        public ValuesExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
            super(exprReader, helper, myFunctionFactory);
            setExprTypes(
                    ExprType.VALUES,
                    ExprType.LETTER,
                    ExprType.MY_FUNCTION
            );
        }

        @Override
        protected Statement exprValues(ExprInfo exprInfo) throws AntlrException {
            return parseRows();
        }

        @Override
        protected Statement exprLetter(ExprInfo exprInfo) throws AntlrException {
            if (!"VALUE".equalsIgnoreCase(exprInfo.getInfo())) {
                throw new AntlrException("SQL语法错误：此处需要VALUES或VALUE");
            }
            return parseRows();
        }

        @Override
        protected Statement exprMyFunction(ExprInfo exprInfo) throws AntlrException {
            if (!"VALUE".equalsIgnoreCase(exprInfo.getInfo())) {
                throw new AntlrException("SQL语法错误：此处需要VALUES或VALUE");
            }
            return parseRows();
        }

        private Statement parseRows() throws AntlrException {
            push();
            setExprTypes(ExprType.INVOKER, ExprType.HELP);
            return expr();
        }

        @Override
        protected Statement exprInvoker(ExprInfo exprInfo) throws AntlrException {
            InvokerExpr invokerExpr = new InvokerExpr(exprReader, myFunctionFactory);
            Statement statement = invokerExpr.expr();
            valuesStatement.setStatement(statement);
            setExprTypes(ExprType.NIL);
            return expr();
        }

        @Override
        protected Statement exprHelp(Statement statement) throws AntlrException {
            valuesStatement.setStatement(statement);
            setExprTypes(ExprType.NIL);
            return expr();
        }

        @Override
        protected Statement nil() {
            return valuesStatement;
        }

    }

    /**
     * ON DUPLICATE KEY UPDATE 子句解析器。
     * 校验固定关键字并解析一个或多个赋值表达式。
     */
    public static class OnDuplicateKeyUpdateExpr extends SqlExpr {
        private final InsertStatement.DuplicateKeyUpdateStatement duplicateKeyUpdateStatement =
                new InsertStatement.DuplicateKeyUpdateStatement();

        public OnDuplicateKeyUpdateExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
            super(exprReader, myFunctionFactory);
            setExprTypes(ExprType.ON);
        }

        @Override
        protected Statement exprOn(ExprInfo exprInfo) throws AntlrException {
            push();
            expectType(ExprType.DUPLICATE);
            push();
            expectWord("KEY");
            push();
            ExprInfo update = exprReader.getLastInfo();
            if (update == null || update.getExprType() != ExprType.UPDATE) {
                throw syntaxError(update, "ON DUPLICATE KEY之后需要UPDATE");
            }
            push();
            ListColumnExpr listColumnExpr = new ListColumnExpr(
                    exprReader,
                    new ExprInfo(ExprType.COMMA, ","),
                    myFunctionFactory
            );
            ListColumnStatement assignments =
                    (ListColumnStatement) listColumnExpr.expr();
            if (assignments.getColumnList().length == 0) {
                throw syntaxError(
                        exprReader.getLastInfo(),
                        "ON DUPLICATE KEY UPDATE之后需要赋值"
                );
            }
            duplicateKeyUpdateStatement.setConditionList(assignments);
            return duplicateKeyUpdateStatement;
        }

        private void expectWord(String expected) throws AntlrException {
            ExprInfo current = exprReader.getLastInfo();
            if (current == null
                    || !expected.equals(current.getInfo().toUpperCase(Locale.ROOT))) {
                throw syntaxError(
                        current,
                        "ON DUPLICATE KEY UPDATE缺少" + expected
                );
            }
        }

        private void expectType(ExprType expected) throws AntlrException {
            ExprInfo current = exprReader.getLastInfo();
            if (current == null || current.getExprType() != expected) {
                throw syntaxError(
                        current,
                        "ON DUPLICATE KEY UPDATE缺少" + expected.name()
                );
            }
        }

        private AntlrException syntaxError(ExprInfo exprInfo, String message) {
            int position = exprInfo == null ? -1 : exprInfo.getStart();
            return new AntlrException(
                    AntlrException.format(
                            "SQL语法错误：" + message,
                            exprReader.getSource(),
                            position
                    ),
                    exprReader.getSource(),
                    position
            );
        }

        @Override
        public Statement nil() {
            return duplicateKeyUpdateStatement;
        }
    }
}
