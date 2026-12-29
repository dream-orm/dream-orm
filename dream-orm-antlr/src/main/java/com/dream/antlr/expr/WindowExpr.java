package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.WindowStatement;

/**
 * 命名窗口子句：WINDOW w AS (...), w2 AS (...)。
 */
public class WindowExpr extends HelperExpr {
    private final WindowStatement windowStatement = new WindowStatement();

    public WindowExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        this(
                exprReader,
                () -> new ListColumnExpr(
                        exprReader,
                        () -> new NamedWindowExpr(exprReader, myFunctionFactory),
                        new ExprInfo(ExprType.COMMA, ","),
                        myFunctionFactory
                ),
                myFunctionFactory
        );
    }

    public WindowExpr(
            ExprReader exprReader,
            Helper helper,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, helper, myFunctionFactory);
        setExprTypes(ExprType.WINDOW);
    }

    @Override
    protected Statement exprWindow(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprHelp(Statement statement) throws AntlrException {
        windowStatement.setWindowList(statement);
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    public Statement nil() {
        return windowStatement;
    }
}
