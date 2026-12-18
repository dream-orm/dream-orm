package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

/**
 * TRUNCATE TABLE 语句解析器。
 *
 * <p>可选的 TABLE 关键字通过 {@code setExprTypes(...)} 分发；省略时由
 * {@code exprNil(...)} 直接进入表名解析。</p>
 */
public final class TruncateDdlExpr extends DdlSupportExpr {
    private DdlStatement statement;

    public TruncateDdlExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.TRUNCATE);
    }

    TruncateDdlExpr(DdlSupportExpr owner) {
        super(owner);
        setExprTypes(ExprType.TRUNCATE);
    }

    @Override
    protected Statement exprTruncate(ExprInfo exprInfo)
            throws AntlrException {
        push();
        setExprTypes(ExprType.TABLE, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprTable(ExprInfo exprInfo)
            throws AntlrException {
        push();
        return finish();
    }

    @Override
    protected Statement exprNil(ExprInfo exprInfo)
            throws AntlrException {
        if (statement == null && acceptList.contains(ExprType.NIL)) {
            return finish();
        }
        return super.exprNil(exprInfo);
    }

    private Statement finish() throws AntlrException {
        statement = new DdlStatement(
                DdlStatement.Kind.TRUNCATE_TABLE
        );
        statement.setName(parseName());
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    public Statement nil() {
        return statement;
    }
}
