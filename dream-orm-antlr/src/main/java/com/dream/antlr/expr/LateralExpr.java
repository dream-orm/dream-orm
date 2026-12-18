package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.LateralStatement;
import com.dream.antlr.smt.Statement;

/**
 * LATERAL 派生表语法解析器。
 */
public class LateralExpr extends HelperExpr {
    private final LateralStatement lateralStatement = new LateralStatement();

    public LateralExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        this(
                exprReader,
                () -> new AliasColumnExpr(exprReader, myFunctionFactory),
                myFunctionFactory
        );
    }

    public LateralExpr(
            ExprReader exprReader,
            Helper helper,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, helper, myFunctionFactory);
        setExprTypes(ExprType.LATERAL);
    }

    @Override
    protected Statement exprLateral(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo current = exprReader.getLastInfo();
        if (current == null
                || current.getExprType() != ExprType.LBRACE) {
            int position = current == null ? -1 : current.getStart();
            throw new AntlrException(
                    AntlrException.format(
                            "SQL语法错误：LATERAL之后需要派生表子查询",
                            exprReader.getSource(),
                            position
                    ),
                    exprReader.getSource(),
                    position
            );
        }
        setExprTypes(ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprHelp(Statement statement) throws AntlrException {
        lateralStatement.setStatement(statement);
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    public Statement nil() {
        return lateralStatement;
    }
}
