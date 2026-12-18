package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.WindowBoundStatement;
import com.dream.antlr.smt.WindowFrameStatement;

import java.util.Locale;

/**
 * 窗口函数 frame 语法：ROWS/RANGE/GROUPS [BETWEEN ... AND ...]。
 */
public class WindowFrameExpr extends SqlExpr {
    private final WindowFrameStatement frameStatement = new WindowFrameStatement();

    public WindowFrameExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.LETTER);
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
    protected Statement exprLetter(ExprInfo exprInfo) throws AntlrException {
        WindowFrameStatement.Unit unit;
        try {
            unit = WindowFrameStatement.Unit.valueOf(
                    exprInfo.getInfo().toUpperCase(Locale.ROOT)
            );
        } catch (IllegalArgumentException e) {
            throw error(exprInfo, "窗口函数仅支持ROWS、RANGE或GROUPS");
        }
        frameStatement.setUnit(unit);
        push();
        ExprInfo current = exprReader.getLastInfo();
        if (current != null && current.getExprType() == ExprType.BETWEEN) {
            push();
            WindowBoundStatement start =
                    new WindowBoundExpr.StartExpr(
                            exprReader,
                            myFunctionFactory
                    ).parse();
            current = exprReader.getLastInfo();
            if (current == null || current.getExprType() != ExprType.AND) {
                throw error(current, "窗口frame的BETWEEN之后需要AND");
            }
            push();
            WindowBoundStatement end =
                    new WindowBoundExpr.EndExpr(
                            exprReader,
                            myFunctionFactory
                    ).parse();
            frameStatement.setStart(start);
            frameStatement.setEnd(end);
        } else {
            frameStatement.setStart(
                    new WindowBoundExpr.StartExpr(
                            exprReader,
                            myFunctionFactory
                    ).parse()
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
