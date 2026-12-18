package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.*;

import java.util.Locale;

/**
 * REPLACE INTO 语句解析器。
 * 支持 MySQL REPLACE 的修饰符、分区、VALUES/VALUE、SET 和 SELECT 写入形式。
 */
public class ReplaceIntoExpr extends HelperExpr {
    private final ReplaceIntoStatement replaceIntoStatement = new ReplaceIntoStatement();

    public ReplaceIntoExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        this(exprReader, () -> new SymbolExpr(exprReader, myFunctionFactory), myFunctionFactory);
    }

    public ReplaceIntoExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
        super(exprReader, helper, myFunctionFactory);
        setExprTypes(ExprType.REPLACE);
    }

    @Override
    protected Statement exprReplace(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo current = exprReader.getLastInfo();
        if (current != null && current.getExprType() == ExprType.HINT) {
            replaceIntoStatement.setHint(new HintStatement(current.getInfo()));
            push();
            current = exprReader.getLastInfo();
        }
        if (current != null
                && ("LOW_PRIORITY".equals(current.getInfo().toUpperCase(Locale.ROOT))
                || "DELAYED".equals(current.getInfo().toUpperCase(Locale.ROOT)))) {
            replaceIntoStatement.setPriority(
                    current.getInfo().toUpperCase(Locale.ROOT)
            );
            push();
        }
        setExprTypes(ExprType.INTO, ExprType.MY_FUNCTION, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprInto(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(ExprType.MY_FUNCTION, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprLBrace(ExprInfo exprInfo) throws AntlrException {
        BraceExpr braceExpr = new BraceExpr(exprReader, myFunctionFactory);
        Statement statement = braceExpr.expr();
        replaceIntoStatement.setColumns(statement);
        setExprTypes(
                ExprType.VALUES,
                ExprType.SELECT,
                ExprType.SET,
                ExprType.MY_FUNCTION,
                ExprType.LETTER
        );
        return expr();
    }

    @Override
    protected Statement exprValues(ExprInfo exprInfo) throws AntlrException {
        InsertExpr.ValuesExpr valuesExpr = new InsertExpr.ValuesExpr(exprReader, myFunctionFactory);
        replaceIntoStatement.setValues(valuesExpr.expr());
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprSelect(ExprInfo exprInfo) throws AntlrException {
        QueryExpr queryExpr = new QueryExpr(exprReader, myFunctionFactory);
        Statement statement = queryExpr.expr();
        replaceIntoStatement.setValues(statement);
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLetter(ExprInfo exprInfo) throws AntlrException {
        if (!"VALUE".equalsIgnoreCase(exprInfo.getInfo())) {
            throw syntaxError(
                    "REPLACE此处需要VALUES、VALUE、SET或SELECT",
                    exprInfo
            );
        }
        parseValueList();
        setExprTypes(ExprType.NIL);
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
            throw syntaxError(
                    "REPLACE SET之后需要赋值",
                    exprReader.getLastInfo()
            );
        }
        replaceIntoStatement.setSetStatement(assignments);
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprPartition(ExprInfo exprInfo) throws AntlrException {
        push();
        TablePartitionStatement partition = new TablePartitionStatement();
        partition.setTable(replaceIntoStatement.getTable());
        partition.setPartitions(
                new BraceExpr(exprReader, myFunctionFactory).expr()
        );
        replaceIntoStatement.setTable(partition);
        setExprTypes(
                ExprType.LBRACE,
                ExprType.VALUES,
                ExprType.SELECT,
                ExprType.SET,
                ExprType.MY_FUNCTION,
                ExprType.LETTER
        );
        return expr();
    }

    @Override
    public Statement nil() {
        return replaceIntoStatement;
    }

    @Override
    protected Statement exprHelp(Statement statement) throws AntlrException {
        replaceIntoStatement.setTable(statement);
        setExprTypes(
                ExprType.LBRACE,
                ExprType.PARTITION,
                ExprType.VALUES,
                ExprType.SELECT,
                ExprType.SET,
                ExprType.MY_FUNCTION,
                ExprType.LETTER
        );
        return expr();
    }

    @Override
    protected Statement exprMyFunction(ExprInfo exprInfo) throws AntlrException {
        // 表名后的 VALUE 是 VALUES 的 MySQL 别名，而不是表名或函数名。
        if (replaceIntoStatement.getTable() != null
                && "VALUE".equalsIgnoreCase(exprInfo.getInfo())) {
            parseValueList();
            setExprTypes(ExprType.NIL);
            return expr();
        }
        push();
        replaceIntoStatement.setTable(new SymbolStatement.LetterStatement(exprInfo.getInfo()));
        setExprTypes(
                ExprType.LBRACE,
                ExprType.PARTITION,
                ExprType.VALUES,
                ExprType.SELECT,
                ExprType.SET,
                ExprType.MY_FUNCTION,
                ExprType.LETTER
        );
        return expr();
    }

    private void parseValueList() throws AntlrException {
        InsertExpr.ValuesExpr valuesExpr =
                new InsertExpr.ValuesExpr(
                        exprReader,
                        myFunctionFactory
                );
        replaceIntoStatement.setValues(valuesExpr.expr());
    }

    private AntlrException syntaxError(String message, ExprInfo exprInfo) {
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
}
