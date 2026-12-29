package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.WindowBoundStatement;

/**
 * 窗口帧边界解析器。起点和终点允许的方向不同，分别由独立解析器处理。
 */
public abstract class WindowBoundExpr extends SqlExpr {
    private WindowBoundStatement boundStatement;
    private Statement offset;
    private boolean unbounded;

    protected WindowBoundExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.CURRENT, ExprType.UNBOUNDED, ExprType.NIL);
    }

    @Override
    protected Statement exprCurrent(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(ExprType.ROW);
        return expr();
    }

    @Override
    protected Statement exprRow(ExprInfo exprInfo) throws AntlrException {
        boundStatement = new WindowBoundStatement();
        boundStatement.setType(WindowBoundStatement.BoundType.CURRENT_ROW);
        push();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprUnbounded(ExprInfo exprInfo) throws AntlrException {
        unbounded = true;
        push();
        setDirectionTypes();
        return expr();
    }

    @Override
    protected Statement exprPreceding(ExprInfo exprInfo) throws AntlrException {
        finishBound(
                unbounded
                        ? WindowBoundStatement.BoundType.UNBOUNDED_PRECEDING
                        : WindowBoundStatement.BoundType.PRECEDING
        );
        return expr();
    }

    @Override
    protected Statement exprFollowing(ExprInfo exprInfo) throws AntlrException {
        finishBound(
                unbounded
                        ? WindowBoundStatement.BoundType.UNBOUNDED_FOLLOWING
                        : WindowBoundStatement.BoundType.FOLLOWING
        );
        return expr();
    }

    private void finishBound(WindowBoundStatement.BoundType type)
            throws AntlrException {
        boundStatement = new WindowBoundStatement();
        boundStatement.setType(type);
        if (!unbounded) {
            boundStatement.setOffset(offset);
        }
        push();
        setExprTypes(ExprType.NIL);
    }

    @Override
    protected Statement exprNil(ExprInfo exprInfo) throws AntlrException {
        if (boundStatement == null && acceptList.contains(ExprType.NIL)) {
            offset = new CompareExpr(exprReader, myFunctionFactory).expr();
            setDirectionTypes();
            return expr();
        }
        return super.exprNil(exprInfo);
    }

    private void setDirectionTypes() {
        if (allowsFollowing()) {
            setExprTypes(ExprType.PRECEDING, ExprType.FOLLOWING);
        } else {
            setExprTypes(ExprType.PRECEDING);
        }
    }

    @Override
    public Statement nil() {
        return boundStatement;
    }

    protected abstract boolean allowsFollowing();

    /**
     * 单个窗口帧边界，或者 BETWEEN 的第一边界。
     */
    public static final class StartExpr extends WindowBoundExpr {
        public StartExpr(
                ExprReader exprReader,
                MyFunctionFactory myFunctionFactory
        ) {
            super(exprReader, myFunctionFactory);
        }

        @Override
        protected boolean allowsFollowing() {
            return false;
        }
    }

    /**
     * BETWEEN 的第二边界。
     */
    public static final class EndExpr extends WindowBoundExpr {
        public EndExpr(
                ExprReader exprReader,
                MyFunctionFactory myFunctionFactory
        ) {
            super(exprReader, myFunctionFactory);
        }

        @Override
        protected boolean allowsFollowing() {
            return true;
        }
    }
}
