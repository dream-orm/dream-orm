package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.Statement;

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
        setExprTypes(
                ExprType.OUTFILE,
                ExprType.DUMPFILE,
                ExprType.INVOKER
        );
        return expr();
    }

    @Override
    protected Statement exprOutfile(ExprInfo exprInfo) throws AntlrException {
        return new SelectIntoOutfileExpr(
                exprReader,
                myFunctionFactory
        ).expr();
    }

    @Override
    protected Statement exprDumpfile(ExprInfo exprInfo) throws AntlrException {
        return new SelectIntoDumpfileExpr(
                exprReader,
                myFunctionFactory
        ).expr();
    }

    @Override
    protected Statement exprInvoker(ExprInfo exprInfo) throws AntlrException {
        return new SelectIntoVariablesExpr(
                exprReader,
                myFunctionFactory
        ).expr();
    }

    @Override
    public Statement nil() {
        return null;
    }
}
