package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.JoinStatement;
import com.dream.antlr.smt.Statement;

/**
 * 表连接语法解析器。
 * 解析连接类型、右侧表因子、ON 条件及 MySQL STRAIGHT_JOIN。
 */
public class JoinExpr extends SqlExpr {
    private JoinStatement joinStatement;
    private ExprType[] ON = new ExprType[]{ExprType.ON};

    public JoinExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.LEFT, ExprType.RIGHT, ExprType.CROSS, ExprType.INNER, ExprType.FULL, ExprType.JOIN, ExprType.LETTER, ExprType.NIL);
    }

    @Override
    protected Statement exprCross(ExprInfo exprInfo) throws AntlrException {
        push();
        joinStatement = new JoinStatement.CrossJoinStatement();
        ON = new ExprType[]{ExprType.ON, ExprType.NIL};
        setExprTypes(ExprType.OUTER, ExprType.JOIN);
        return expr();
    }

    @Override
    protected Statement exprLeft(ExprInfo exprInfo) throws AntlrException {
        push();
        joinStatement = new JoinStatement.LeftJoinStatement();
        setExprTypes(ExprType.OUTER, ExprType.JOIN);
        return expr();
    }

    @Override
    protected Statement exprRight(ExprInfo exprInfo) throws AntlrException {
        push();
        joinStatement = new JoinStatement.RightJoinStatement();
        setExprTypes(ExprType.OUTER, ExprType.JOIN);
        return expr();
    }

    @Override
    protected Statement exprOuter(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(ExprType.JOIN);
        return expr();
    }

    @Override
    protected Statement exprInner(ExprInfo exprInfo) throws AntlrException {
        push();
        joinStatement = new JoinStatement.InnerJoinStatement();
        setExprTypes(ExprType.OUTER, ExprType.JOIN);
        return expr();
    }

    @Override
    protected Statement exprFull(ExprInfo exprInfo) throws AntlrException {
        push();
        joinStatement = new JoinStatement.FullJoinStatement();
        setExprTypes(ExprType.OUTER, ExprType.JOIN);
        return expr();
    }

    @Override
    protected Statement exprJoin(ExprInfo exprInfo) throws AntlrException {
        push();
        if (joinStatement == null) {
            joinStatement = new JoinStatement.InnerJoinStatement();
        }
        joinStatement.setJoinTable(
                new TableFactorExpr(exprReader, myFunctionFactory).expr()
        );
        setExprTypes(ON);
        return expr();
    }

    @Override
    protected Statement exprLetter(ExprInfo exprInfo) throws AntlrException {
        if (!"STRAIGHT_JOIN".equalsIgnoreCase(exprInfo.getInfo())) {
            throw new AntlrException(
                    AntlrException.format(
                            "SQL语法错误：此处需要JOIN或STRAIGHT_JOIN",
                            exprReader.getSource(),
                            exprInfo.getStart()
                    ),
                    exprReader.getSource(),
                    exprInfo.getStart()
            );
        }
        push();
        // STRAIGHT_JOIN 使用内连接的 AST 结构，通过独立标志控制目标方言渲染。
        JoinStatement.InnerJoinStatement straightJoin =
                new JoinStatement.InnerJoinStatement();
        straightJoin.setStraightJoin(true);
        straightJoin.setJoinTable(
                new TableFactorExpr(exprReader, myFunctionFactory).expr()
        );
        joinStatement = straightJoin;
        setExprTypes(ExprType.ON, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprOn(ExprInfo exprInfo) throws AntlrException {
        push();
        CompareExpr operTreeExpr = new CompareExpr(exprReader, myFunctionFactory);
        Statement statement = operTreeExpr.expr();
        joinStatement.setOn(statement);
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    public Statement nil() {
        return joinStatement;
    }

    /**
     * 逗号连接表因子解析器。
     */
    public static class CommaJoinExpr extends HelperExpr {
        private JoinStatement joinStatement;

        public CommaJoinExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
            this(exprReader, () -> {
                return new TableFactorExpr(exprReader, myFunctionFactory);
            }, myFunctionFactory);
        }

        public CommaJoinExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
            super(exprReader, helper, myFunctionFactory);
            setExprTypes(ExprType.HELP);
        }

        @Override
        protected Statement nil() {
            return joinStatement;
        }

        @Override
        protected Statement exprHelp(Statement statement) throws AntlrException {
            joinStatement = new JoinStatement.CommaJoinStatement();
            joinStatement.setJoinTable(statement);
            setExprTypes(ExprType.NIL);
            return joinStatement;
        }
    }
}
