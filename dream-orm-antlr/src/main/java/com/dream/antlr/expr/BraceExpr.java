package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.BraceStatement;
import com.dream.antlr.smt.Statement;

/**
 * 括号表达式解析器。
 * 解析普通括号表达式、子查询以及 VALUES ROW(...) 表值构造器，并生成对应 AST 节点。
 */
public class BraceExpr extends HelperExpr {
    private final BraceStatement brace = new BraceStatement();

    public BraceExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        this(exprReader, () -> new ListColumnExpr(exprReader, new ExprInfo(ExprType.COMMA, ","), myFunctionFactory), myFunctionFactory);

    }

    public BraceExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
        super(exprReader, helper, myFunctionFactory);
        setExprTypes(ExprType.LBRACE);
    }


    @Override
    protected Statement exprLBrace(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo current = exprReader.getLastInfo();
        ExprInfo next = exprReader.next();
        // 需要同时看到 VALUES 和 ROW 才能确认是表值构造器，避免误判普通 VALUES 列表。
        if (current != null
                && current.getExprType() == ExprType.VALUES
                && next != null
                && "ROW".equalsIgnoreCase(next.getInfo())) {
            brace.setStatement(
                    new TableValueExpr(exprReader, myFunctionFactory).expr()
            );
            setExprTypes(ExprType.RBRACE);
            return expr();
        }
        setExprTypes(ExprType.HELP, ExprType.SELECT);
        return expr();
    }


    @Override
    protected Statement exprRBrace(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprSelect(ExprInfo exprInfo) throws AntlrException {
        QueryExpr queryExpr = new QueryExpr(exprReader, myFunctionFactory);
        brace.setStatement(queryExpr.expr());
        setExprTypes(ExprType.RBRACE);
        return expr();
    }

    @Override
    public Statement nil() {
        return brace;
    }

    @Override
    protected Statement exprHelp(Statement statement) throws AntlrException {
        brace.setStatement(statement);
        setExprTypes(ExprType.RBRACE);
        return expr();
    }
}
