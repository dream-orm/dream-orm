package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.WindowBoundStatement;
import com.dream.antlr.smt.WindowFrameStatement;

/**
 * 窗口函数 frame 语法：ROWS/RANGE/GROUPS [BETWEEN ... AND ...]。
 */
public class WindowFrameExpr extends SqlExpr {
    private final WindowFrameStatement frameStatement = new WindowFrameStatement();

    public WindowFrameExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        super(exprReader, myFunctionFactory);
        setExprTypes(
                ExprType.ROWS,
                ExprType.RANGE,
                ExprType.GROUPS
        );
    }

    static AntlrException syntaxError(ExprReader exprReader, ExprInfo exprInfo, String message) {
        int position = exprInfo == null ? -1 : exprInfo.getStart();
        return new AntlrException(
                AntlrException.format(
                        "SQL语法错误：" + message,
                        exprReader.getSource(),
                        position
                ),
                exprReader.getSource(),
                position
        );
    }

    @Override
    protected Statement exprRows(ExprInfo exprInfo) throws AntlrException {
        return parseFrame(WindowFrameStatement.Unit.ROWS);
    }

    @Override
    protected Statement exprRange(ExprInfo exprInfo) throws AntlrException {
        return parseFrame(WindowFrameStatement.Unit.RANGE);
    }

    @Override
    protected Statement exprGroups(ExprInfo exprInfo) throws AntlrException {
        return parseFrame(WindowFrameStatement.Unit.GROUPS);
    }

    private Statement parseFrame(WindowFrameStatement.Unit unit)
            throws AntlrException {
        frameStatement.setUnit(unit);
        push();
        ExprInfo current = exprReader.getLastInfo();
        if (current != null && current.getExprType() == ExprType.BETWEEN) {
            push();
            WindowBoundStatement start =
                    (WindowBoundStatement) new WindowBoundExpr.StartExpr(
                            exprReader,
                            myFunctionFactory
                    ).expr();
            current = exprReader.getLastInfo();
            if (current == null || current.getExprType() != ExprType.AND) {
                throw error(current, "窗口frame的BETWEEN之后需要AND");
            }
            push();
            WindowBoundStatement end =
                    (WindowBoundStatement) new WindowBoundExpr.EndExpr(
                            exprReader,
                            myFunctionFactory
                    ).expr();
            frameStatement.setStart(start);
            frameStatement.setEnd(end);
        } else {
            frameStatement.setStart(
                    (WindowBoundStatement) new WindowBoundExpr.StartExpr(
                            exprReader,
                            myFunctionFactory
                    ).expr()
            );
        }
        return frameStatement;
    }

    private AntlrException error(ExprInfo exprInfo, String message) {
        return syntaxError(exprReader, exprInfo, message);
    }

    @Override
    public Statement nil() {
        return frameStatement;
    }
}
