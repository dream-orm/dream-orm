package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.*;

import java.util.Locale;

/**
 * MySQL JSON_TABLE 表函数解析器。
 */
public class JsonTableExpr extends SqlExpr {
    private final JsonTableStatement jsonTableStatement =
            new JsonTableStatement();

    public JsonTableExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.MY_FUNCTION);
    }

    @Override
    protected Statement exprMyFunction(ExprInfo exprInfo) throws AntlrException {
        if (!"JSON_TABLE".equalsIgnoreCase(exprInfo.getInfo())) {
            throw syntaxError(exprInfo, "此处需要JSON_TABLE");
        }
        push();
        expect(ExprType.LBRACE, "JSON_TABLE之后需要括号");
        push();
        jsonTableStatement.setSource(
                new CompareExpr(exprReader, myFunctionFactory).expr()
        );
        expect(ExprType.COMMA, "JSON_TABLE第一个参数之后需要逗号");
        push();
        jsonTableStatement.setPath(
                new CompareExpr(exprReader, myFunctionFactory).expr()
        );
        expectWord("COLUMNS");
        push();
        expect(ExprType.LBRACE, "COLUMNS之后需要括号");
        push();
        jsonTableStatement.setColumns(parseColumns());
        expect(ExprType.RBRACE, "JSON_TABLE缺少右括号");
        push();
        return parseAlias(jsonTableStatement);
    }

    private Statement parseAlias(Statement statement) throws AntlrException {
        ExprInfo current = exprReader.getLastInfo();
        boolean explicitAs = current != null
                && current.getExprType() == ExprType.AS;
        if (!explicitAs
                && (current == null
                || (current.getExprType() != ExprType.LETTER
                && current.getExprType() != ExprType.SINGLE_MARK))) {
            return statement;
        }
        if (explicitAs) {
            push();
            current = exprReader.getLastInfo();
            if (current == null
                    || (current.getExprType() != ExprType.LETTER
                    && current.getExprType() != ExprType.SINGLE_MARK)) {
                throw syntaxError(current, "JSON_TABLE的AS之后需要别名");
            }
        }
        Statement alias = new SymbolExpr(
                exprReader,
                myFunctionFactory
        ).expr();
        AliasStatement aliasStatement = new AliasStatement();
        aliasStatement.setColumn(statement);
        aliasStatement.setAlias(alias);
        aliasStatement.setShowAlias(explicitAs);
        return aliasStatement;
    }

    private ListColumnStatement parseColumns() throws AntlrException {
        ListColumnStatement columns = new ListColumnStatement(",");
        ExprInfo current = exprReader.getLastInfo();
        if (current != null && current.getExprType() == ExprType.RBRACE) {
            throw syntaxError(current, "JSON_TABLE COLUMNS不能为空");
        }
        while (current != null && current.getExprType() != ExprType.RBRACE) {
            if (isWord(current, "NESTED")) {
                columns.add(parseNestedColumn());
            } else {
                columns.add(parseColumn());
            }
            current = exprReader.getLastInfo();
            if (current != null && current.getExprType() == ExprType.COMMA) {
                push();
                current = exprReader.getLastInfo();
            } else if (current == null
                    || current.getExprType() != ExprType.RBRACE) {
                throw syntaxError(current, "JSON_TABLE列定义之后需要逗号或右括号");
            }
        }
        expect(ExprType.RBRACE, "JSON_TABLE列定义缺少右括号");
        push();
        return columns;
    }

    private JsonTableStatement.ColumnStatement parseNestedColumn()
            throws AntlrException {
        JsonTableStatement.ColumnStatement column =
                new JsonTableStatement.ColumnStatement();
        column.setNested(true);
        push();
        if (isWord(exprReader.getLastInfo(), "PATH")) {
            push();
        }
        column.setPath(
                new CompareExpr(exprReader, myFunctionFactory).expr()
        );
        expectWord("COLUMNS");
        push();
        expect(ExprType.LBRACE, "NESTED COLUMNS之后需要括号");
        push();
        column.setColumns(parseColumns());
        return column;
    }

    private JsonTableStatement.ColumnStatement parseColumn()
            throws AntlrException {
        JsonTableStatement.ColumnStatement column =
                new JsonTableStatement.ColumnStatement();
        ExprInfo nameInfo = exprReader.getLastInfo();
        if (nameInfo == null
                || (nameInfo.getExprType() != ExprType.LETTER
                && nameInfo.getExprType() != ExprType.SINGLE_MARK)) {
            throw syntaxError(nameInfo, "JSON_TABLE列定义需要列名");
        }
        column.setName(
                nameInfo.getExprType() == ExprType.SINGLE_MARK
                        ? new SymbolStatement.SingleMarkStatement(
                        nameInfo.getInfo()
                )
                        : new SymbolStatement.LetterStatement(
                        nameInfo.getInfo()
                )
        );
        push();
        ExprInfo typeInfo = exprReader.getLastInfo();
        if (typeInfo == null || !isTypeToken(typeInfo)) {
            throw syntaxError(typeInfo, "JSON_TABLE列定义缺少类型");
        }
        column.setTypeName(typeInfo.getInfo());
        push();
        if (exprReader.getLastInfo() != null
                && exprReader.getLastInfo().getExprType()
                == ExprType.LBRACE) {
            column.setTypeParams(
                    new BraceExpr(exprReader, myFunctionFactory).expr()
            );
        }
        ExprInfo current = exprReader.getLastInfo();
        if (current != null
                && (current.getExprType() == ExprType.SIGNED
                || current.getExprType() == ExprType.UNSIGNED)) {
            column.setTypeSuffix(
                    current.getInfo().toUpperCase(Locale.ROOT)
            );
            push();
        }
        parseTypeOptions(column);
        current = exprReader.getLastInfo();
        if (current != null
                && current.getExprType() == ExprType.EXISTS) {
            column.setExists(true);
            push();
            expectWord("PATH");
            push();
            column.setPath(
                    new CompareExpr(exprReader, myFunctionFactory).expr()
            );
        } else if (isWord(current, "PATH")) {
            push();
            column.setPath(
                    new CompareExpr(exprReader, myFunctionFactory).expr()
            );
        }
        parseOnClauses(column);
        return column;
    }

    private void parseTypeOptions(
            JsonTableStatement.ColumnStatement column
    ) throws AntlrException {
        while (true) {
            ExprInfo current = exprReader.getLastInfo();
            if (current != null
                    && current.getExprType() == ExprType.CHARACTER) {
                if (column.getCharacterSet() != null) {
                    throw syntaxError(current, "JSON_TABLE CHARACTER SET重复定义");
                }
                push();
                ExprInfo set = exprReader.getLastInfo();
                if (set == null || set.getExprType() != ExprType.SET) {
                    throw syntaxError(set, "CHARACTER之后需要SET");
                }
                push();
                column.setCharacterSet(
                        new SymbolExpr(exprReader, myFunctionFactory).expr()
                );
            } else if (current != null
                    && current.getExprType() == ExprType.COLLATE) {
                if (column.getCollation() != null) {
                    throw syntaxError(current, "JSON_TABLE COLLATE重复定义");
                }
                push();
                column.setCollation(
                        new SymbolExpr(exprReader, myFunctionFactory).expr()
                );
            } else {
                return;
            }
        }
    }

    private void parseOnClauses(
            JsonTableStatement.ColumnStatement column
    ) throws AntlrException {
        ExprInfo current = exprReader.getLastInfo();
        while (current != null
                && current.getExprType() != ExprType.COMMA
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
                        "JSON_TABLE ON子句之前需要NULL、DEFAULT或ERROR"
                );
            }
            expect(ExprType.ON, "JSON_TABLE值之后需要ON");
            push();
            current = exprReader.getLastInfo();
            if (current != null
                    && current.getExprType() == ExprType.EMPTY) {
                clause.setEvent(
                        JsonTableStatement.OnClauseStatement.Event.EMPTY
                );
                if (column.getOnEmpty() != null) {
                    throw syntaxError(current, "ON EMPTY重复定义");
                }
                column.setOnEmpty(clause);
            } else if (isWord(current, "ERROR")) {
                clause.setEvent(
                        JsonTableStatement.OnClauseStatement.Event.ERROR
                );
                if (column.getOnError() != null) {
                    throw syntaxError(current, "ON ERROR重复定义");
                }
                column.setOnError(clause);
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
                && type != ExprType.EXISTS
                && !isWord(exprInfo, "PATH")
                && !isWord(exprInfo, "COLUMNS");
    }

    private void expect(ExprType expected, String message)
            throws AntlrException {
        ExprInfo current = exprReader.getLastInfo();
        if (current == null || current.getExprType() != expected) {
            throw syntaxError(current, message);
        }
    }

    private void expectWord(String expected) throws AntlrException {
        ExprInfo current = exprReader.getLastInfo();
        if (!isWord(current, expected)) {
            throw syntaxError(current, "此处需要" + expected);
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
        return jsonTableStatement;
    }
}
