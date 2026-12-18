package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.GroupStatement;
import com.dream.antlr.smt.Statement;

/**
 * GROUP BY 子句解析器。
 * 解析分组表达式列表以及 MySQL WITH ROLLUP 选项。
 */
public class GroupExpr extends HelperExpr {
    private final GroupStatement groupStatement = new GroupStatement();

    public GroupExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        this(exprReader, () -> new ListColumnExpr(exprReader, new ExprInfo(ExprType.COMMA, ","), myFunctionFactory), myFunctionFactory);
    }

    public GroupExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
        super(exprReader, helper, myFunctionFactory);
        setExprTypes(ExprType.GROUP);
    }

    @Override
    protected Statement exprGroup(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(ExprType.BY);
        return expr();
    }

    @Override
    protected Statement exprBy(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(ExprType.HELP);
        return expr();
    }

    @Override
    public Statement nil() {
        return groupStatement;
    }

    @Override
    protected Statement exprHelp(Statement statement) throws AntlrException {
        groupStatement.setGroup(statement);
        setExprTypes(ExprType.WITH, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprWith(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(ExprType.ROLLUP);
        return expr();
    }

    @Override
    protected Statement exprRollup(ExprInfo exprInfo) throws AntlrException {
        groupStatement.setRollup(true);
        push();
        setExprTypes(ExprType.NIL);
        return expr();
    }
}
