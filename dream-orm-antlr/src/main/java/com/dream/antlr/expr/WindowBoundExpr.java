package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.WindowBoundStatement;

import java.util.Locale;

/**
 * 窗口帧边界解析器。起点和终点允许的方向不同，分别由独立解析器处理。
 */
public abstract class WindowBoundExpr {
    protected final ExprReader exprReader;
    protected final MyFunctionFactory myFunctionFactory;

    protected WindowBoundExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        this.exprReader = exprReader;
        this.myFunctionFactory = myFunctionFactory;
    }

    public final WindowBoundStatement parse() throws AntlrException {
        ExprInfo current = exprReader.getLastInfo();
        if (isWord(current, "CURRENT")) {
            exprReader.push();
            ExprInfo row = exprReader.getLastInfo();
            if (!isWord(row, "ROW")) {
                throw WindowFrameExpr.syntaxError(
                        exprReader,
                        row,
                        "CURRENT之后需要ROW"
                );
            }
            exprReader.push();
            WindowBoundStatement bound = new WindowBoundStatement();
            bound.setType(WindowBoundStatement.BoundType.CURRENT_ROW);
            return bound;
        }
        if (isWord(current, "UNBOUNDED")) {
            exprReader.push();
            ExprInfo direction = exprReader.getLastInfo();
            WindowBoundStatement.BoundType type;
            if (isWord(direction, "PRECEDING")) {
                type = WindowBoundStatement.BoundType.UNBOUNDED_PRECEDING;
            } else if (allowsFollowing()
                    && isWord(direction, "FOLLOWING")) {
                type = WindowBoundStatement.BoundType.UNBOUNDED_FOLLOWING;
            } else {
                throw WindowFrameExpr.syntaxError(
                        exprReader,
                        direction,
                        allowsFollowing()
                                ? "UNBOUNDED之后需要PRECEDING或FOLLOWING"
                                : "frame起点仅支持UNBOUNDED PRECEDING"
                );
            }
            exprReader.push();
            WindowBoundStatement bound = new WindowBoundStatement();
            bound.setType(type);
            return bound;
        }

        Statement offset =
                new CompareExpr(exprReader, myFunctionFactory).expr();
        ExprInfo direction = exprReader.getLastInfo();
        WindowBoundStatement.BoundType type;
        if (isWord(direction, "PRECEDING")) {
            type = WindowBoundStatement.BoundType.PRECEDING;
        } else if (allowsFollowing()
                && isWord(direction, "FOLLOWING")) {
            type = WindowBoundStatement.BoundType.FOLLOWING;
        } else {
            throw WindowFrameExpr.syntaxError(
                    exprReader,
                    direction,
                    allowsFollowing()
                            ? "frame边界之后需要PRECEDING或FOLLOWING"
                            : "frame起点仅支持PRECEDING"
            );
        }
        exprReader.push();
        WindowBoundStatement bound = new WindowBoundStatement();
        bound.setType(type);
        bound.setOffset(offset);
        return bound;
    }

    protected abstract boolean allowsFollowing();

    private boolean isWord(ExprInfo exprInfo, String word) {
        return exprInfo != null
                && word.equals(exprInfo.getInfo().toUpperCase(Locale.ROOT));
    }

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
