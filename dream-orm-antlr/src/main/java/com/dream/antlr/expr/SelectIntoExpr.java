package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.Statement;

import java.util.Locale;

/**
 * MySQL SELECT ... INTO 子句分发器。
 */
public class SelectIntoExpr extends SqlExpr {
    public SelectIntoExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.INTO);
    }

    @Override
    protected Statement exprInto(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo current = exprReader.getLastInfo();
        if (isWord(current, "OUTFILE")) {
            return new SelectIntoOutfileExpr(
                    exprReader,
                    myFunctionFactory
            ).expr();
        }
        if (isWord(current, "DUMPFILE")) {
            return new SelectIntoDumpfileExpr(
                    exprReader,
                    myFunctionFactory
            ).expr();
        }
        if (current == null
                || current.getExprType() != ExprType.INVOKER) {
            int position = current == null ? -1 : current.getStart();
            throw new AntlrException(
                    AntlrException.format(
                            "SQL语法错误：INTO之后需要用户变量",
                            exprReader.getSource(),
                            position
                    ),
                    exprReader.getSource(),
                    position
            );
        }
        return new SelectIntoVariablesExpr(
                exprReader,
                myFunctionFactory
        ).expr();
    }

    private boolean isWord(ExprInfo exprInfo, String word) {
        return exprInfo != null
                && word.equals(exprInfo.getInfo().toUpperCase(Locale.ROOT));
    }

    @Override
    public Statement nil() {
        return null;
    }
}
