package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.ForUpdateStatement;
import com.dream.antlr.smt.Statement;

/**
 * MySQL 旧式 LOCK IN SHARE MODE，统一归一化为 FOR SHARE。
 */
public class LockInShareModeExpr extends SqlExpr {
    private final ForUpdateStatement lockStatement = new ForUpdateStatement();

    public LockInShareModeExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.LOCK);
    }

    @Override
    protected Statement exprLock(ExprInfo exprInfo) throws AntlrException {
        push();
        expect(ExprType.IN, "LOCK之后需要IN");
        push();
        expect(ExprType.SHARE, "IN之后需要SHARE");
        push();
        expect(ExprType.MODE, "SHARE之后需要MODE");
        push();
        lockStatement.setShare(true);
        setExprTypes(ExprType.NIL);
        return expr();
    }

    private void expect(ExprType expected, String message)
            throws AntlrException {
        ExprInfo current = exprReader.getLastInfo();
        if (current == null || current.getExprType() != expected) {
            throw error(current, message);
        }
    }

    private AntlrException error(ExprInfo exprInfo, String message) {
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
    public Statement nil() {
        return lockStatement;
    }
}
