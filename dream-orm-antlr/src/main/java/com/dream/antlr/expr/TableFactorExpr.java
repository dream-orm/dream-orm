package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.Statement;

/**
 * FROM/JOIN 中的表因子，支持普通表、别名、LATERAL 及 JSON_TABLE。
 */
public class TableFactorExpr extends HelperExpr {
    private Statement statement;

    public TableFactorExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        this(
                exprReader,
                () -> new AliasColumnExpr(exprReader, myFunctionFactory),
                myFunctionFactory
        );
    }

    public TableFactorExpr(
            ExprReader exprReader,
            Helper helper,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, helper, myFunctionFactory);
        setExprTypes(
                ExprType.LATERAL,
                ExprType.JSON_TABLE,
                ExprType.MY_FUNCTION,
                ExprType.HELP,
                ExprType.NIL
        );
    }

    @Override
    protected Statement exprLateral(ExprInfo exprInfo) throws AntlrException {
        statement = new LateralExpr(exprReader, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprMyFunction(ExprInfo exprInfo) throws AntlrException {
        throw new AntlrException(
                "SQL语法错误：不支持的MySQL表函数" + exprInfo.getInfo()
        );
    }

    @Override
    protected Statement exprJsonTable(ExprInfo exprInfo) throws AntlrException {
        statement = new JsonTableExpr(exprReader, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprHelp(Statement statement) throws AntlrException {
        this.statement = statement;
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    public Statement nil() {
        return statement;
    }
}
