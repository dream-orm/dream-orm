package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.WithStatement;

/**
 * WITH CTE 语法解析器。
 * 解析可选 RECURSIVE 标志、一个或多个 CTE 定义及其后的查询或 DML 主体。
 */
public class WithExpr extends SqlExpr {
    private final WithStatement withStatement = new WithStatement();

    public WithExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.WITH);
    }

    @Override
    protected Statement exprWith(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo current = exprReader.getLastInfo();
        if (current != null
                && current.getExprType() == ExprType.RECURSIVE) {
            withStatement.setRecursive(true);
            push();
        }
        ListColumnExpr listColumnExpr = new ListColumnExpr(exprReader, () -> new WithAliasExpr(exprReader, myFunctionFactory), new ExprInfo(ExprType.COMMA, ","), myFunctionFactory);
        withStatement.setAliasStatement(listColumnExpr.expr());
        DMLExpr dmlExpr = new DMLExpr(exprReader, myFunctionFactory);
        withStatement.setStatement(dmlExpr.expr());
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement nil() {
        return withStatement;
    }
}
