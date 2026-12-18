package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.SelectIntoStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.SymbolStatement;

import java.util.Locale;

/**
 * SELECT ... INTO OUTFILE 'path' [导出选项]。
 */
public class SelectIntoOutfileExpr extends SqlExpr {
    private final SelectIntoStatement selectIntoStatement =
            new SelectIntoStatement();

    public SelectIntoOutfileExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.LETTER);
    }

    @Override
    protected Statement exprLetter(ExprInfo exprInfo) throws AntlrException {
        if (!isWord(exprInfo, "OUTFILE")) {
            throw syntaxError(exprInfo, "此处需要OUTFILE");
        }
        selectIntoStatement.setMode(SelectIntoStatement.Mode.OUTFILE);
        push();
        ExprInfo target = exprReader.getLastInfo();
        if (target == null || target.getExprType() != ExprType.STR) {
            throw syntaxError(target, "INTO文件模式需要字符串路径");
        }
        selectIntoStatement.setTargets(
                new SymbolStatement.StrStatement(target.getInfo())
        );
        push();
        parseCharacterSet();
        parseExportOptions();
        return selectIntoStatement;
    }

    private void parseCharacterSet() throws AntlrException {
        ExprInfo current = exprReader.getLastInfo();
        if (!isWord(current, "CHARACTER")) {
            return;
        }
        push();
        ExprInfo set = exprReader.getLastInfo();
        if (set == null || set.getExprType() != ExprType.SET) {
            throw syntaxError(set, "CHARACTER之后需要SET");
        }
        push();
        ExprInfo characterSet = exprReader.getLastInfo();
        if (characterSet == null
                || characterSet.getExprType() != ExprType.LETTER) {
            throw syntaxError(characterSet, "CHARACTER SET之后需要字符集");
        }
        selectIntoStatement.setCharacterSet(characterSet.getInfo());
        push();
    }

    private void parseExportOptions() throws AntlrException {
        while (true) {
            ExprInfo current = exprReader.getLastInfo();
            if (isWord(current, "FIELDS")) {
                parseFields();
            } else if (isWord(current, "LINES")) {
                parseLines();
            } else {
                return;
            }
        }
    }

    private void parseFields() throws AntlrException {
        push();
        boolean parsed = false;
        while (true) {
            ExprInfo current = exprReader.getLastInfo();
            if (isWord(current, "TERMINATED")) {
                parseByValue();
                selectIntoStatement.setFieldsTerminated(consumeValue());
                parsed = true;
            } else if (isWord(current, "OPTIONALLY")) {
                push();
                expectWord("ENCLOSED");
                parseByValue();
                selectIntoStatement.setFieldsOptionallyEnclosed(
                        consumeValue()
                );
                selectIntoStatement.setOptionallyKeyword(true);
                parsed = true;
            } else if (isWord(current, "ENCLOSED")) {
                parseByValue();
                selectIntoStatement.setFieldsOptionallyEnclosed(
                        consumeValue()
                );
                selectIntoStatement.setOptionallyKeyword(false);
                parsed = true;
            } else if (isWord(current, "ESCAPED")) {
                parseByValue();
                selectIntoStatement.setFieldsEscaped(consumeValue());
                parsed = true;
            } else {
                break;
            }
        }
        if (!parsed) {
            throw syntaxError(
                    exprReader.getLastInfo(),
                    "FIELDS之后需要导出选项"
            );
        }
    }

    private void parseLines() throws AntlrException {
        push();
        boolean parsed = false;
        while (true) {
            ExprInfo current = exprReader.getLastInfo();
            if (isWord(current, "STARTING")) {
                parseByValue();
                selectIntoStatement.setLinesStarting(consumeValue());
                parsed = true;
            } else if (isWord(current, "TERMINATED")) {
                parseByValue();
                selectIntoStatement.setLinesTerminated(consumeValue());
                parsed = true;
            } else {
                break;
            }
        }
        if (!parsed) {
            throw syntaxError(
                    exprReader.getLastInfo(),
                    "LINES之后需要导出选项"
            );
        }
    }

    private void parseByValue() throws AntlrException {
        push();
        ExprInfo by = exprReader.getLastInfo();
        if (by == null || by.getExprType() != ExprType.BY) {
            throw syntaxError(by, "导出选项之后需要BY");
        }
        push();
    }

    private Statement consumeValue() throws AntlrException {
        ExprInfo value = exprReader.getLastInfo();
        if (value == null || value.getExprType() != ExprType.STR) {
            throw syntaxError(value, "导出选项BY之后需要字符串");
        }
        push();
        return new SymbolStatement.StrStatement(value.getInfo());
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
        return selectIntoStatement;
    }
}
