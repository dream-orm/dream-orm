package com.dream.antlr.expr;

import com.dream.antlr.config.Constant;
import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.SymbolStatement;
import com.dream.antlr.smt.WithStatement;

/**
 * 单个 CTE 定义解析器。
 *
 * <p>可独立解析 {@code name[(columns)] AS (query)} 片段，返回
 * {@link WithStatement.WithAliasStatement}；也可由 {@link WithExpr}
 * 作为逗号分隔 CTE 列表中的一个元素复用。</p>
 */
public class WithAliasExpr extends HelperExpr {
    private final WithStatement.WithAliasStatement withAliasStatement =
            new WithStatement.WithAliasStatement();

    public WithAliasExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        this(
                exprReader,
                () -> new BraceExpr(exprReader, myFunctionFactory),
                myFunctionFactory
        );
    }

    public WithAliasExpr(
            ExprReader exprReader,
            Helper helper,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, helper, myFunctionFactory);
        setExprTypes(Constant.IDENTIFIER_KEYWORD).addExprTypes(
                ExprType.LETTER,
                ExprType.SINGLE_MARK,
                ExprType.MY_FUNCTION
        );
    }

    @Override
    protected Statement exprLetter(ExprInfo exprInfo) throws AntlrException {
        push();
        withAliasStatement.setAliasStatement(
                new SymbolStatement.LetterStatement(exprInfo.getInfo())
        );
        setExprTypes(ExprType.AS, ExprType.LBRACE);
        return expr();
    }

    @Override
    protected Statement exprSingleMark(ExprInfo exprInfo)
            throws AntlrException {
        push();
        withAliasStatement.setAliasStatement(
                new SymbolStatement.SingleMarkStatement(exprInfo.getInfo())
        );
        setExprTypes(ExprType.AS, ExprType.LBRACE);
        return expr();
    }

    @Override
    protected Statement exprMyFunction(ExprInfo exprInfo)
            throws AntlrException {
        return setAlias(exprInfo);
    }

    @Override
    protected Statement exprKeyWord(ExprInfo exprInfo)
            throws AntlrException {
        return setAlias(exprInfo);
    }

    @Override
    protected Statement exprFunction(ExprInfo exprInfo)
            throws AntlrException {
        return setAlias(exprInfo);
    }

    private Statement setAlias(ExprInfo exprInfo) throws AntlrException {
        push();
        withAliasStatement.setAliasStatement(
                new SymbolStatement.LetterStatement(exprInfo.getInfo())
        );
        setExprTypes(ExprType.AS, ExprType.LBRACE);
        return expr();
    }

    @Override
    protected Statement exprLBrace(ExprInfo exprInfo)
            throws AntlrException {
        // CTE 名称后、AS 前的括号是显式列清单，例如 cte(id,name) AS (...)。
        BraceExpr braceExpr = new BraceExpr(exprReader, myFunctionFactory);
        withAliasStatement.setColumns(braceExpr.expr());
        setExprTypes(ExprType.AS);
        return expr();
    }

    @Override
    protected Statement exprAs(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprHelp(Statement statement)
            throws AntlrException {
        withAliasStatement.setStatement(statement);
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    public Statement nil() {
        return withAliasStatement;
    }
}
