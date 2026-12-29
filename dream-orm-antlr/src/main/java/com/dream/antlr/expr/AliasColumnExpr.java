package com.dream.antlr.expr;

import com.dream.antlr.config.Constant;
import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.AliasStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.SymbolStatement;
import com.dream.antlr.smt.TablePartitionStatement;

/**
 * 表和派生表别名语法解析器。
 * 解析可选 AS、普通别名及派生表后的列别名清单，并生成 AliasStatement。
 */
public class AliasColumnExpr extends HelperExpr {
    AliasStatement aliasStatement = new AliasStatement();

    public AliasColumnExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        this(exprReader, () -> new CompareExpr(exprReader, myFunctionFactory), myFunctionFactory);
    }

    public AliasColumnExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
        super(exprReader, helper, myFunctionFactory);
        setExprTypes(ExprType.HELP, ExprType.STAR);
    }

    @Override
    protected Statement exprHelp(Statement statement) throws AntlrException {
        aliasStatement.setColumn(statement);
        setExprTypes(Constant.IDENTIFIER_KEYWORD).addExprTypes(
                ExprType.PARTITION,
                ExprType.LETTER,
                ExprType.SINGLE_MARK,
                ExprType.STR,
                ExprType.JAVA_STR,
                ExprType.AS,
                ExprType.MY_FUNCTION,
                ExprType.NIL
        );
        return expr();
    }

    @Override
    protected Statement exprKeyWord(ExprInfo exprInfo) throws AntlrException {
        return exprAlias(exprInfo);
    }

    @Override
    protected Statement exprFunction(ExprInfo exprInfo) throws AntlrException {
        return exprAlias(exprInfo);
    }

    @Override
    protected Statement exprPartition(ExprInfo exprInfo) throws AntlrException {
        push();
        TablePartitionStatement tablePartitionStatement =
                new TablePartitionStatement();
        tablePartitionStatement.setTable(aliasStatement.getColumn());
        tablePartitionStatement.setPartitions(
                new BraceExpr(exprReader, myFunctionFactory).expr()
        );
        aliasStatement.setColumn(tablePartitionStatement);
        setAliasFollowTypes();
        return expr();
    }

    @Override
    protected Statement exprLetter(ExprInfo exprInfo) throws AntlrException {
        return exprAlias(exprInfo);
    }

    @Override
    protected Statement exprSingleMark(ExprInfo exprInfo) throws AntlrException {
        return exprAlias(exprInfo);
    }

    @Override
    protected Statement exprStr(ExprInfo exprInfo) throws AntlrException {
        return exprAlias(exprInfo);
    }

    @Override
    protected Statement exprJavaStr(ExprInfo exprInfo) throws AntlrException {
        return exprAlias(exprInfo);
    }

    @Override
    protected Statement exprMyFunction(ExprInfo exprInfo) throws AntlrException {
        return exprAlias(exprInfo);
    }

    protected Statement exprAlias(ExprInfo exprInfo) throws AntlrException {
        if (exprInfo.getExprType() == ExprType.MY_FUNCTION) {
            // 部分关键字会被词法器归为函数 token，用作别名时直接还原为普通标识符。
            aliasStatement.setAlias(
                    new SymbolStatement.LetterStatement(exprInfo.getInfo())
            );
            push();
        } else {
            SymbolExpr symbolExpr = new SymbolExpr(
                    exprReader,
                    myFunctionFactory
            );
            aliasStatement.setAlias(symbolExpr.expr());
        }
        setExprTypes(ExprType.LBRACE, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLBrace(ExprInfo exprInfo) throws AntlrException {
        // 表别名后的括号是派生表可选的列别名清单。
        aliasStatement.setColumns(
                new BraceExpr(exprReader, myFunctionFactory).expr()
        );
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprStar(ExprInfo exprInfo) throws AntlrException {
        push();
        aliasStatement.setColumn(new SymbolStatement.LetterStatement(exprInfo.getInfo()));
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprAs(ExprInfo exprInfo) throws AntlrException {
        push();
        aliasStatement.setShowAlias(true);
        setExprTypes(Constant.IDENTIFIER_KEYWORD).addExprTypes(
                ExprType.LETTER,
                ExprType.SINGLE_MARK,
                ExprType.STR,
                ExprType.JAVA_STR,
                ExprType.MY_FUNCTION
        );
        return expr();
    }

    private void setAliasFollowTypes() {
        setExprTypes(Constant.IDENTIFIER_KEYWORD).addExprTypes(
                ExprType.LETTER,
                ExprType.SINGLE_MARK,
                ExprType.STR,
                ExprType.JAVA_STR,
                ExprType.AS,
                ExprType.MY_FUNCTION,
                ExprType.NIL
        );
    }

    @Override
    public Statement nil() {
        if (aliasStatement.getAlias() == null) {
            return aliasStatement.getColumn();
        } else {
            return aliasStatement;
        }
    }
}
