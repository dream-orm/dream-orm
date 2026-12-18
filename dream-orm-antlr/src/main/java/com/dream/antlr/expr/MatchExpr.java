package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.MatchStatement;
import com.dream.antlr.smt.Statement;

import java.util.Locale;

/**
 * MySQL MATCH(columns) AGAINST(expr [modifier]) 解析器。
 */
public class MatchExpr extends SqlExpr {
    private final MatchStatement matchStatement = new MatchStatement();

    public MatchExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.MATCH);
    }

    @Override
    protected Statement exprMatch(ExprInfo exprInfo) throws AntlrException {
        push();
        Statement columns = new BraceExpr(exprReader, myFunctionFactory).expr();
        matchStatement.setColumns(columns);
        ExprInfo against = exprReader.getLastInfo();
        if (against == null
                || against.getExprType() != ExprType.AGAINST) {
            throw syntaxError(against, "MATCH列之后需要AGAINST");
        }
        push();
        ExprInfo open = exprReader.getLastInfo();
        if (open == null || open.getExprType() != ExprType.LBRACE) {
            throw syntaxError(open, "AGAINST之后需要括号");
        }
        push();
        matchStatement.setAgainst(
                new OperExpr(exprReader, myFunctionFactory).expr()
        );
        matchStatement.setModifier(parseModifier());
        return matchStatement;
    }

    private String parseModifier() throws AntlrException {
        StringBuilder modifier = new StringBuilder();
        ExprInfo current = exprReader.getLastInfo();
        if (current != null && current.getExprType() == ExprType.IN) {
            modifier.append("IN ");
            push();
            current = exprReader.getLastInfo();
            if (isWord(current, "NATURAL")) {
                modifier.append("NATURAL ");
                consumeKeyword(current, "NATURAL");
                consumeKeyword(exprReader.getLastInfo(), "LANGUAGE");
                modifier.append("LANGUAGE ");
                consumeKeyword(exprReader.getLastInfo(), "MODE");
                modifier.append("MODE");
            } else if (isWord(current, "BOOLEAN")) {
                modifier.append("BOOLEAN ");
                consumeKeyword(current, "BOOLEAN");
                consumeKeyword(exprReader.getLastInfo(), "MODE");
                modifier.append("MODE");
            } else {
                throw syntaxError(current, "IN之后需要NATURAL LANGUAGE或BOOLEAN");
            }
            current = exprReader.getLastInfo();
        }
        if (current != null && current.getExprType() == ExprType.WITH) {
            if (modifier.length() > 0) {
                modifier.append(" ");
            }
            modifier.append("WITH ");
            push();
            consumeKeyword(exprReader.getLastInfo(), "QUERY");
            modifier.append("QUERY ");
            consumeKeyword(exprReader.getLastInfo(), "EXPANSION");
            modifier.append("EXPANSION");
            current = exprReader.getLastInfo();
        }
        if (current == null || current.getExprType() != ExprType.RBRACE) {
            throw syntaxError(current, "AGAINST表达式缺少右括号");
        }
        push();
        return modifier.length() == 0 ? null : modifier.toString();
    }

    private void consumeKeyword(ExprInfo current, String keyword)
            throws AntlrException {
        if (!isWord(current, keyword)) {
            throw syntaxError(current, "此处需要" + keyword);
        }
        push();
    }

    private boolean isWord(ExprInfo exprInfo, String word) {
        return exprInfo != null
                && word.equals(exprInfo.getInfo().toUpperCase(Locale.ROOT));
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
        return matchStatement;
    }
}
