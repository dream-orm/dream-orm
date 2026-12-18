package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.ForUpdateStatement;
import com.dream.antlr.smt.ListColumnStatement;
import com.dream.antlr.smt.Statement;

/**
 * SELECT 锁定子句解析器。
 * 解析 FOR UPDATE、FOR SHARE、OF 表列表以及 NOWAIT、SKIP LOCKED 等互斥等待策略。
 */
public class ForUpdateExpr extends SqlExpr {
    private ForUpdateStatement forUpdateStatement = new ForUpdateStatement();

    public ForUpdateExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.FOR);
    }

    @Override
    protected Statement exprFor(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(ExprType.UPDATE, ExprType.SHARE);
        return expr();
    }

    @Override
    protected Statement exprUpdate(ExprInfo exprInfo) throws AntlrException {
        push();
        return lockModifiers();
    }

    @Override
    protected Statement exprShare(ExprInfo exprInfo) throws AntlrException {
        forUpdateStatement.setShare(true);
        push();
        return lockModifiers();
    }

    private Statement lockModifiers() throws AntlrException {
        setExprTypes(
                ExprType.OF,
                ExprType.NOWAIT,
                ExprType.SKIP,
                ExprType.NIL
        );
        return expr();
    }

    @Override
    protected Statement exprOf(ExprInfo exprInfo) throws AntlrException {
        push();
        ListColumnStatement ofList = new ListColumnStatement(",");
        while (true) {
            ExprInfo table = exprReader.getLastInfo();
            if (table == null
                    || (table.getExprType() != ExprType.LETTER
                    && table.getExprType() != ExprType.SINGLE_MARK)) {
                throw syntaxError(table, "OF之后需要表名");
            }
            ofList.add(new SymbolExpr(exprReader, myFunctionFactory).expr());
            ExprInfo current = exprReader.getLastInfo();
            if (current != null && current.getExprType() == ExprType.COMMA) {
                push();
                continue;
            }
            break;
        }
        forUpdateStatement.setOfList(ofList);
        return lockModifiers();
    }

    @Override
    protected Statement exprNoWait(ExprInfo exprInfo) throws AntlrException {
        forUpdateStatement.setNoWait(true);
        push();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprSkip(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(ExprType.LOCKED);
        return expr();
    }

    @Override
    protected Statement exprLocked(ExprInfo exprInfo) throws AntlrException {
        forUpdateStatement.setSkipLocked(true);
        push();
        setExprTypes(ExprType.NIL);
        return expr();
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
        return forUpdateStatement;
    }
}
