package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.SymbolStatement;
import com.dream.antlr.smt.WithStatement;

import java.util.Locale;

/**
 * WITH CTE 语法解析器。
 * 解析可选 RECURSIVE 标志、一个或多个 CTE 定义及其后的查询或 DML 主体。
 */
public class WithExpr extends SqlExpr {
    private final WithStatement withStatement = new WithStatement();

    public WithExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.WITH);
    }

    static boolean isWord(ExprInfo exprInfo, String word) {
        return exprInfo != null
                && word.equals(exprInfo.getInfo().toUpperCase(Locale.ROOT));
    }

    @Override
    protected Statement exprWith(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo current = exprReader.getLastInfo();
        if (isWord(current, "RECURSIVE")) {
            withStatement.setRecursive(true);
            push();
        }
        ListColumnExpr listColumnExpr = new ListColumnExpr(exprReader, () -> new WithAliasExpr(exprReader, myFunctionFactory), new ExprInfo(ExprType.COMMA, ","), myFunctionFactory);
        withStatement.setAliasStatement(listColumnExpr.expr());
        DMLExpr dmlExpr = new DMLExpr(exprReader, myFunctionFactory);
        withStatement.setStatement(dmlExpr.expr());
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement nil() {
        return withStatement;
    }
}

/**
 * 单个 CTE 定义解析器。
 * 解析 CTE 名称、可选列清单、AS 子查询及最终查询主体。
 */
class WithAliasExpr extends HelperExpr {
    private final WithStatement.WithAliasStatement withAliasStatement = new WithStatement.WithAliasStatement();

    public WithAliasExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        this(exprReader, () -> new BraceExpr(exprReader, myFunctionFactory), myFunctionFactory);
    }

    public WithAliasExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
        super(exprReader, helper, myFunctionFactory);
        setExprTypes(
                ExprType.LETTER,
                ExprType.SINGLE_MARK,
                ExprType.MY_FUNCTION
        );
    }

    @Override
    protected Statement exprLetter(ExprInfo exprInfo) throws AntlrException {
        push();
        withAliasStatement.setAliasStatement(new SymbolStatement.LetterStatement(exprInfo.getInfo()));
        setExprTypes(ExprType.AS, ExprType.LBRACE);
        return expr();
    }

    @Override
    protected Statement exprSingleMark(ExprInfo exprInfo) throws AntlrException {
        push();
        withAliasStatement.setAliasStatement(new SymbolStatement.SingleMarkStatement(exprInfo.getInfo()));
        setExprTypes(ExprType.AS, ExprType.LBRACE);
        return expr();
    }

    @Override
    protected Statement exprMyFunction(ExprInfo exprInfo) throws AntlrException {
        push();
        withAliasStatement.setAliasStatement(
                new SymbolStatement.LetterStatement(exprInfo.getInfo())
        );
        setExprTypes(ExprType.AS, ExprType.LBRACE);
        return expr();
    }

    @Override
    protected Statement exprLBrace(ExprInfo exprInfo) throws AntlrException {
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
    protected Statement nil() {
        return withAliasStatement;
    }

    @Override
    protected Statement exprHelp(Statement statement) throws AntlrException {
        withAliasStatement.setStatement(statement);
        setExprTypes(ExprType.NIL);
        return expr();
    }
}
