package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.GroupStatement;
import com.dream.antlr.smt.Statement;

import java.util.Locale;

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
        ExprInfo current = exprReader.getLastInfo();
        if (current == null
                || !"ROLLUP".equals(current.getInfo().toUpperCase(Locale.ROOT))) {
            throw syntaxError(current);
        }
        groupStatement.setRollup(true);
        push();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    private AntlrException syntaxError(ExprInfo exprInfo) {
        int position = exprInfo == null ? -1 : exprInfo.getStart();
        return new AntlrException(
                AntlrException.format(
                        "SQL语法错误：WITH之后需要ROLLUP",
                        exprReader.getSource(),
                        position
                ),
                exprReader.getSource(),
                position
        );
    }
}
