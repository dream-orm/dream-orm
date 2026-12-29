package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

/**
 * ALTER TABLE 列位置解析器。
 *
 * <p>仅分发 FIRST、AFTER；其他 token 通过 NIL 返回空位置。</p>
 */
public final class ColumnPositionExpr extends DdlSupportExpr {
    private DdlStatement.ColumnPosition statement;

    public ColumnPositionExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        init();
    }

    ColumnPositionExpr(DdlSupportExpr owner) {
        super(owner);
        init();
    }

    private void init() {
        setExprTypes(ExprType.FIRST, ExprType.AFTER, ExprType.NIL);
    }

    @Override
    protected Statement exprFirst(ExprInfo exprInfo)
            throws AntlrException {
        push();
        statement = DdlStatement.ColumnPosition.first();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprAfter(ExprInfo exprInfo)
            throws AntlrException {
        push();
        statement = DdlStatement.ColumnPosition.after(parseName());
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    public Statement nil() {
        return statement;
    }
}
