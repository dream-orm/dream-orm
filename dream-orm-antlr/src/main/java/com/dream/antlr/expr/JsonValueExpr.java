package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.JsonTableStatement;
import com.dream.antlr.smt.JsonValueStatement;
import com.dream.antlr.smt.Statement;

import java.util.Locale;

/**
 * MySQL JSON_VALUE 函数解析器。
 */
public class JsonValueExpr extends SqlExpr {
    private final JsonValueStatement jsonValueStatement =
            new JsonValueStatement();

    public JsonValueExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.JSON_VALUE);
    }

    @Override
    protected Statement exprJsonValue(ExprInfo exprInfo) throws AntlrException {
        push();
        expect(ExprType.LBRACE, "JSON_VALUE之后需要括号");
        push();
        jsonValueStatement.setSource(
                new CompareExpr(exprReader, myFunctionFactory).expr()
        );
        expect(ExprType.COMMA, "JSON_VALUE第一个参数之后需要逗号");
        push();
        jsonValueStatement.setPath(
                new CompareExpr(exprReader, myFunctionFactory).expr()
        );
        ExprInfo current = exprReader.getLastInfo();
        if (current != null
                && current.getExprType() == ExprType.RETURNING) {
            parseReturning();
            current = exprReader.getLastInfo();
        }
        parseOnClauses();
        expect(ExprType.RBRACE, "JSON_VALUE缺少右括号");
        push();
        return jsonValueStatement;
    }

    private void parseReturning() throws AntlrException {
        push();
        ExprInfo type = exprReader.getLastInfo();
        if (type == null || !isTypeToken(type)) {
            throw syntaxError(type, "RETURNING之后需要类型");
        }
        jsonValueStatement.setReturnType(type.getInfo());
        push();
        if (exprReader.getLastInfo() != null
                && exprReader.getLastInfo().getExprType()
                == ExprType.LBRACE) {
            jsonValueStatement.setReturnTypeParams(
                    new BraceExpr(exprReader, myFunctionFactory).expr()
            );
        }
        ExprInfo current = exprReader.getLastInfo();
        if (current != null
                && (current.getExprType() == ExprType.SIGNED
                || current.getExprType() == ExprType.UNSIGNED)) {
            jsonValueStatement.setReturnTypeSuffix(
                    current.getInfo().toUpperCase(Locale.ROOT)
            );
            push();
        }
    }

    private void parseOnClauses() throws AntlrException {
        ExprInfo current = exprReader.getLastInfo();
        while (current != null
                && current.getExprType() != ExprType.RBRACE) {
            JsonTableStatement.OnClauseStatement clause =
                    new JsonTableStatement.OnClauseStatement();
            if (current.getExprType() == ExprType.NULL) {
                clause.setMode(JsonTableStatement.OnClauseStatement.Mode.NULL);
                push();
            } else if (isWord(current, "ERROR")) {
                clause.setMode(JsonTableStatement.OnClauseStatement.Mode.ERROR);
                push();
            } else if (current != null
                    && current.getExprType() == ExprType.DEFAULT) {
                clause.setMode(JsonTableStatement.OnClauseStatement.Mode.DEFAULT);
                push();
                clause.setValue(
                        new OperExpr(exprReader, myFunctionFactory).expr()
                );
            } else {
                throw syntaxError(
                        current,
                        "JSON_VALUE ON子句之前需要NULL、DEFAULT或ERROR"
                );
            }
            expect(ExprType.ON, "JSON_VALUE值之后需要ON");
            push();
            current = exprReader.getLastInfo();
            if (current != null
                    && current.getExprType() == ExprType.EMPTY) {
                clause.setEvent(
                        JsonTableStatement.OnClauseStatement.Event.EMPTY
                );
                if (jsonValueStatement.getOnEmpty() != null) {
                    throw syntaxError(current, "ON EMPTY重复定义");
                }
                jsonValueStatement.setOnEmpty(clause);
            } else if (isWord(current, "ERROR")) {
                clause.setEvent(
                        JsonTableStatement.OnClauseStatement.Event.ERROR
                );
                if (jsonValueStatement.getOnError() != null) {
                    throw syntaxError(current, "ON ERROR重复定义");
                }
                jsonValueStatement.setOnError(clause);
            } else {
                throw syntaxError(current, "ON之后需要EMPTY或ERROR");
            }
            push();
            current = exprReader.getLastInfo();
        }
    }

    private boolean isTypeToken(ExprInfo exprInfo) {
        ExprType type = exprInfo.getExprType();
        return type != ExprType.COMMA
                && type != ExprType.RBRACE
                && type != ExprType.LBRACE
                && type != ExprType.ON
                && type != ExprType.STR
                && type != ExprType.JAVA_STR;
    }

    private void expect(ExprType expected, String message)
            throws AntlrException {
        ExprInfo current = exprReader.getLastInfo();
        if (current == null || current.getExprType() != expected) {
            throw syntaxError(current, message);
        }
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
        return jsonValueStatement;
    }
}
