package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.SelectIntoStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.SymbolStatement;

/**
 * SELECT ... INTO OUTFILE 'path' [导出选项]。
 */
public class SelectIntoOutfileExpr extends SqlExpr {
    private final SelectIntoStatement selectIntoStatement =
            new SelectIntoStatement();
    private ExprType exportSection;

    public SelectIntoOutfileExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.OUTFILE);
    }

    @Override
    protected Statement exprOutfile(ExprInfo exprInfo) throws AntlrException {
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
        setExportTypes();
        return expr();
    }

    @Override
    protected Statement exprCharacter(ExprInfo exprInfo)
            throws AntlrException {
        push();
        setExprTypes(ExprType.SET);
        return expr();
    }

    @Override
    protected Statement exprSet(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo characterSet = exprReader.getLastInfo();
        if (characterSet == null
                || characterSet.getExprType() != ExprType.LETTER) {
            throw syntaxError(characterSet, "CHARACTER SET之后需要字符集");
        }
        selectIntoStatement.setCharacterSet(characterSet.getInfo());
        push();
        setExportTypes();
        return expr();
    }

    @Override
    protected Statement exprFields(ExprInfo exprInfo) throws AntlrException {
        exportSection = ExprType.FIELDS;
        push();
        setExprTypes(
                ExprType.TERMINATED,
                ExprType.OPTIONALLY,
                ExprType.ENCLOSED,
                ExprType.ESCAPED
        );
        return expr();
    }

    @Override
    protected Statement exprLines(ExprInfo exprInfo) throws AntlrException {
        exportSection = ExprType.LINES;
        push();
        setExprTypes(ExprType.STARTING, ExprType.TERMINATED);
        return expr();
    }

    @Override
    protected Statement exprTerminated(ExprInfo exprInfo)
            throws AntlrException {
        parseByValue();
        Statement value = consumeValue();
        if (exportSection == ExprType.FIELDS) {
            selectIntoStatement.setFieldsTerminated(value);
        } else {
            selectIntoStatement.setLinesTerminated(value);
        }
        return finishSectionOption();
    }

    @Override
    protected Statement exprOptionally(ExprInfo exprInfo)
            throws AntlrException {
        push();
        expectType(
                exprReader.getLastInfo(),
                ExprType.ENCLOSED,
                "ENCLOSED"
        );
        parseByValue();
        selectIntoStatement.setFieldsOptionallyEnclosed(consumeValue());
        selectIntoStatement.setOptionallyKeyword(true);
        return finishSectionOption();
    }

    @Override
    protected Statement exprEnclosed(ExprInfo exprInfo)
            throws AntlrException {
        parseByValue();
        selectIntoStatement.setFieldsOptionallyEnclosed(consumeValue());
        selectIntoStatement.setOptionallyKeyword(false);
        return finishSectionOption();
    }

    @Override
    protected Statement exprEscaped(ExprInfo exprInfo)
            throws AntlrException {
        parseByValue();
        selectIntoStatement.setFieldsEscaped(consumeValue());
        return finishSectionOption();
    }

    @Override
    protected Statement exprStarting(ExprInfo exprInfo)
            throws AntlrException {
        parseByValue();
        selectIntoStatement.setLinesStarting(consumeValue());
        return finishSectionOption();
    }

    private Statement finishSectionOption() throws AntlrException {
        if (exportSection == ExprType.FIELDS) {
            setExprTypes(
                    ExprType.TERMINATED,
                    ExprType.OPTIONALLY,
                    ExprType.ENCLOSED,
                    ExprType.ESCAPED,
                    ExprType.FIELDS,
                    ExprType.LINES,
                    ExprType.NIL
            );
        } else {
            setExprTypes(
                    ExprType.STARTING,
                    ExprType.TERMINATED,
                    ExprType.FIELDS,
                    ExprType.LINES,
                    ExprType.NIL
            );
        }
        return expr();
    }

    private void setExportTypes() {
        setExprTypes(
                ExprType.CHARACTER,
                ExprType.FIELDS,
                ExprType.LINES,
                ExprType.NIL
        );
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

    private void expectType(
            ExprInfo current,
            ExprType expected,
            String message
    ) throws AntlrException {
        if (current == null || current.getExprType() != expected) {
            throw syntaxError(current, "此处需要" + message);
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
        return selectIntoStatement;
    }
}
