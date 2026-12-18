package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.BraceStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.UnionStatement;

/**
 * 集合运算解析器。
 * 解析 UNION、INTERSECT、EXCEPT 及其 ALL/DISTINCT 修饰符和右侧查询。
 */
public class UnionExpr extends HelperExpr {
    private final UnionStatement unionStatement = new UnionStatement();
    private final String operator;
    private boolean parenthesized;

    public UnionExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        this(exprReader, myFunctionFactory, "UNION");
    }

    public UnionExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory,
            String operator
    ) {
        this(
                exprReader,
                () -> new QueryExpr(exprReader, myFunctionFactory),
                myFunctionFactory,
                operator
        );
    }

    public UnionExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
        this(exprReader, helper, myFunctionFactory, "UNION");
    }

    public UnionExpr(
            ExprReader exprReader,
            Helper helper,
            MyFunctionFactory myFunctionFactory,
            String operator
    ) {
        super(exprReader, helper, myFunctionFactory);
        this.operator = operator;
        // 运算符名称与 ExprType 枚举名保持一致，便于同一解析器分发 UNION/INTERSECT/EXCEPT。
        setExprTypes(ExprType.valueOf(operator));
    }

    @Override
    protected Statement exprUnion(ExprInfo exprInfo) throws AntlrException {
        return exprOperator();
    }

    @Override
    protected Statement exprIntersect(ExprInfo exprInfo) throws AntlrException {
        return exprOperator();
    }

    @Override
    protected Statement exprExcept(ExprInfo exprInfo) throws AntlrException {
        return exprOperator();
    }

    private Statement exprOperator() throws AntlrException {
        unionStatement.setOperator(operator);
        push();
        setExprTypes(
                ExprType.LBRACE,
                ExprType.ALL,
                ExprType.DISTINCT,
                ExprType.HELP
        );
        return expr();
    }

    @Override
    protected Statement exprAll(ExprInfo exprInfo) throws AntlrException {
        push();
        unionStatement.setAll(true);
        setExprTypes(ExprType.LBRACE, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprDistinct(ExprInfo exprInfo) throws AntlrException {
        push();
        unionStatement.setAll(false);
        setExprTypes(ExprType.LBRACE, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprLBrace(ExprInfo exprInfo) throws AntlrException {
        push();
        parenthesized = true;
        setExprTypes(ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprHelp(Statement statement) throws AntlrException {
        unionStatement.setStatement(
                parenthesized
                        ? new BraceStatement(statement)
                        : statement
        );
        if (parenthesized) {
            setExprTypes(ExprType.RBRACE);
        } else {
            setExprTypes(ExprType.NIL);
        }
        return expr();
    }

    @Override
    protected Statement exprRBrace(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    public Statement nil() {
        return unionStatement;
    }
}
