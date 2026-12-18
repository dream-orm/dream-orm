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
 * SELECT ... INTO DUMPFILE 'path'。
 */
public class SelectIntoDumpfileExpr extends SqlExpr {
    private final SelectIntoStatement selectIntoStatement =
            new SelectIntoStatement();

    public SelectIntoDumpfileExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.LETTER);
    }

    @Override
    protected Statement exprLetter(ExprInfo exprInfo) throws AntlrException {
        if (!isWord(exprInfo, "DUMPFILE")) {
            throw syntaxError(exprInfo, "此处需要DUMPFILE");
        }
        selectIntoStatement.setMode(SelectIntoStatement.Mode.DUMPFILE);
        push();
        ExprInfo target = exprReader.getLastInfo();
        if (target == null || target.getExprType() != ExprType.STR) {
            throw syntaxError(target, "INTO文件模式需要字符串路径");
        }
        selectIntoStatement.setTargets(
                new SymbolStatement.StrStatement(target.getInfo())
        );
        push();
        return selectIntoStatement;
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
