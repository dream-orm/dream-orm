package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.ForUpdateStatement;
import com.dream.antlr.smt.Statement;

import java.util.Locale;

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
        expectWord("SHARE");
        push();
        expectWord("MODE");
        push();
        lockStatement.setShare(true);
        return lockStatement;
    }

    private void expect(ExprType expected, String message)
            throws AntlrException {
        ExprInfo current = exprReader.getLastInfo();
        if (current == null || current.getExprType() != expected) {
            throw error(current, message);
        }
    }

    private void expectWord(String expected) throws AntlrException {
        ExprInfo current = exprReader.getLastInfo();
        if (current == null
                || !expected.equals(current.getInfo().toUpperCase(Locale.ROOT))) {
            throw error(current, "此处需要" + expected);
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
