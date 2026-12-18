package com.dream.antlr.expr;

import com.dream.antlr.config.Constant;
import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.NamedWindowStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.SymbolStatement;
import com.dream.antlr.smt.WindowSpecificationStatement;

/**
 * 单个命名窗口定义。
 */
public class NamedWindowExpr extends SqlExpr {
    private final NamedWindowStatement namedWindowStatement =
            new NamedWindowStatement();

    public NamedWindowExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(Constant.IDENTIFIER_KEYWORD).addExprTypes(
                ExprType.LETTER,
                ExprType.SINGLE_MARK
        );
    }

    @Override
    protected Statement exprLetter(ExprInfo exprInfo) throws AntlrException {
        namedWindowStatement.setName(
                new SymbolStatement.LetterStatement(exprInfo.getInfo())
        );
        push();
        setExprTypes(ExprType.AS);
        return expr();
    }

    @Override
    protected Statement exprSingleMark(ExprInfo exprInfo) throws AntlrException {
        namedWindowStatement.setName(
                new SymbolStatement.SingleMarkStatement(exprInfo.getInfo())
        );
        push();
        setExprTypes(ExprType.AS);
        return expr();
    }

    @Override
    protected Statement exprKeyWord(ExprInfo exprInfo) throws AntlrException {
        return exprLetter(exprInfo);
    }

    @Override
    protected Statement exprFunction(ExprInfo exprInfo) throws AntlrException {
        return exprLetter(exprInfo);
    }

    @Override
    protected Statement exprAs(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo current = exprReader.getLastInfo();
        if (current == null || current.getExprType() != ExprType.LBRACE) {
            int position = current == null ? -1 : current.getStart();
            throw new AntlrException(
                    AntlrException.format(
                            "SQL语法错误：AS之后需要窗口定义",
                            exprReader.getSource(),
                            position
                    ),
                    exprReader.getSource(),
                    position
            );
        }
        namedWindowStatement.setSpecification(
                (WindowSpecificationStatement)
                        new WindowSpecificationExpr(
                                exprReader,
                                myFunctionFactory
                        ).expr()
        );
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    public Statement nil() {
        return namedWindowStatement;
    }
}
