package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.OverStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.SymbolStatement;
import com.dream.antlr.smt.WindowSpecificationStatement;

/**
 * OVER 窗口调用解析器。
 * 支持直接引用命名窗口，或解析包含 PARTITION BY、ORDER BY 和 frame 的完整窗口定义。
 */
public class OverExpr extends SqlExpr {
    private final OverStatement overStatement = new OverStatement();

    public OverExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.OVER);
    }

    @Override
    protected Statement exprOver(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo current = exprReader.getLastInfo();
        if (current == null) {
            throw syntaxError(current, "OVER之后需要窗口名或窗口定义");
        }
        if (current.getExprType() == ExprType.LBRACE) {
            overStatement.setSpecification(
                    (WindowSpecificationStatement)
                            new WindowSpecificationExpr(
                                    exprReader,
                                    myFunctionFactory
                            ).expr()
            );
        } else if (current.getExprType() == ExprType.LETTER
                || current.getExprType() == ExprType.SINGLE_MARK) {
            overStatement.setWindowName(toSymbol(current));
            push();
        } else {
            throw syntaxError(current, "OVER之后需要窗口名或窗口定义");
        }
        setExprTypes(ExprType.NIL);
        return expr();
    }

    private Statement toSymbol(ExprInfo exprInfo) {
        if (exprInfo.getExprType() == ExprType.SINGLE_MARK) {
            return new SymbolStatement.SingleMarkStatement(exprInfo.getInfo());
        }
        return new SymbolStatement.LetterStatement(exprInfo.getInfo());
    }

    private AntlrException syntaxError(ExprInfo exprInfo, String message) {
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
    protected Statement nil() {
        return overStatement;
    }
}
