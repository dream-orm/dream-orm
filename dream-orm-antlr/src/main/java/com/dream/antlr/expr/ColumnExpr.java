package com.dream.antlr.expr;

import com.dream.antlr.config.Constant;
import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.*;
import com.dream.antlr.util.ExprUtil;

/**
 * 主表达式解析器。
 * 处理字段引用、函数、CASE、括号、INVOKER、INTERVAL、字面量、BINARY 和 MATCH 等表达式，并支持后缀 COLLATE。
 */
public class ColumnExpr extends HelperExpr {
    private Statement statement;

    public ColumnExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        this(exprReader, () -> new SymbolExpr(exprReader, myFunctionFactory), myFunctionFactory);
    }

    public ColumnExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
        super(exprReader, helper, myFunctionFactory);
        setExprTypes(Constant.FUNCTION).addExprTypes(
                ExprType.CASE,
                ExprType.LBRACE,
                ExprType.INVOKER,
                ExprType.INTERVAL,
                ExprType.VALUES,
                ExprType.MATCH,
                ExprType.BINARY,
                ExprType.LITERAL,
                ExprType.HELP
        );
    }

    @Override
    protected Statement exprFunction(ExprInfo exprInfo) throws AntlrException {
        if (ExprUtil.isIdentifierKeyword(exprInfo.getExprType())) {
            ExprInfo next = exprReader.next();
            if (next == null || next.getExprType() != ExprType.LBRACE) {
                statement = new SymbolExpr(
                        exprReader,
                        myFunctionFactory
                ).expr();
                return finishExpression();
            }
        }
        FuncOverExpr functionExpr = new FuncOverExpr(exprReader, myFunctionFactory);
        statement = functionExpr.expr();
        return finishExpression();
    }

    @Override
    protected Statement exprRow(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }


    @Override
    protected Statement exprCase(ExprInfo exprInfo) throws AntlrException {
        CaseExpr caseExpr = new CaseExpr(exprReader, myFunctionFactory);
        statement = caseExpr.expr();
        return finishExpression();
    }

    @Override
    protected Statement exprLBrace(ExprInfo exprInfo) throws AntlrException {
        BraceExpr braceExpr = new BraceExpr(exprReader, myFunctionFactory);
        statement = braceExpr.expr();
        return finishExpression();
    }

    @Override
    protected Statement exprInvoker(ExprInfo exprInfo) throws AntlrException {
        InvokerExpr invokerExpr = new InvokerExpr(exprReader, myFunctionFactory);
        statement = invokerExpr.expr();
        return finishExpression();
    }

    @Override
    protected Statement exprInterval(ExprInfo exprInfo) throws AntlrException {
        IntervalExpr intervalExpr = new IntervalExpr(exprReader, myFunctionFactory);
        statement = intervalExpr.expr();
        return finishExpression();
    }

    @Override
    protected Statement exprValues(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo open = exprReader.getLastInfo();
        if (open == null || open.getExprType() != ExprType.LBRACE) {
            throw invalidValuesReference(exprInfo);
        }
        push();
        ExprInfo first = exprReader.getLastInfo();
        if (first == null || first.getExprType() == ExprType.RBRACE) {
            if (first != null) {
                push();
            }
            throw invalidValuesReference(exprInfo);
        }
        Statement column = new CompareExpr(exprReader, myFunctionFactory).expr();
        ExprInfo close = exprReader.getLastInfo();
        if (close == null || close.getExprType() != ExprType.RBRACE) {
            throw invalidValuesReference(exprInfo);
        }
        push();
        InsertStatement.ValuesReferenceStatement valuesReferenceStatement =
                new InsertStatement.ValuesReferenceStatement();
        valuesReferenceStatement.setColumn(column);
        statement = valuesReferenceStatement;
        return finishExpression();
    }

    @Override
    protected Statement exprMatch(ExprInfo exprInfo) throws AntlrException {
        statement = new MatchExpr(exprReader, myFunctionFactory).expr();
        return finishExpression();
    }

    @Override
    protected Statement exprBinary(ExprInfo exprInfo) throws AntlrException {
        push();
        Statement operand = new ColumnExpr(
                exprReader,
                myFunctionFactory
        ).expr();
        BinaryStatement binaryStatement = new BinaryStatement();
        binaryStatement.setStatement(operand);
        statement = binaryStatement;
        return finishExpression();
    }

    @Override
    protected Statement exprCollate(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo current = exprReader.getLastInfo();
        if (current == null
                || (current.getExprType() != ExprType.LETTER
                && current.getExprType() != ExprType.SINGLE_MARK)) {
            throw new AntlrException("COLLATE之后需要排序规则名称");
        }
        Statement collation = new SymbolExpr(
                exprReader,
                myFunctionFactory
        ).expr();
        CollateStatement collateStatement = new CollateStatement();
        collateStatement.setStatement(statement);
        collateStatement.setCollation(collation);
        statement = collateStatement;
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLiteral(ExprInfo exprInfo) throws AntlrException {
        statement = new LiteralStatement(exprInfo.getInfo());
        push();
        return finishExpression();
    }

    private Statement finishExpression() throws AntlrException {
        // COLLATE 是后缀运算符，所有基本表达式和函数调用都允许继续接排序规则。
        setExprTypes(ExprType.COLLATE, ExprType.NIL);
        return expr();
    }

    private AntlrException invalidValuesReference(ExprInfo exprInfo) {
        return new AntlrException(
                AntlrException.format(
                        "SQL语法错误：VALUES()仅支持一个字段",
                        exprReader.getSource(),
                        exprInfo.getStart()
                ),
                exprReader.getSource(),
                exprInfo.getStart()
        );
    }

    @Override
    public Statement nil() {
        return statement;
    }

    @Override
    protected Statement exprHelp(Statement statement) throws AntlrException {
        this.statement = statement;
        return finishExpression();
    }
}
