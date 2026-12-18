package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.ForUpdateStatement;
import com.dream.antlr.smt.ListColumnStatement;
import com.dream.antlr.smt.Statement;

import java.util.Locale;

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
        ExprInfo mode = exprReader.getLastInfo();
        if (mode != null && mode.getExprType() == ExprType.UPDATE) {
            push();
        } else if (isWord(mode, "SHARE")) {
            forUpdateStatement.setShare(true);
            push();
        } else {
            throw syntaxError(mode, "FOR之后需要UPDATE或SHARE");
        }
        parseModifiers();
        return forUpdateStatement;
    }

    private void parseModifiers() throws AntlrException {
        while (true) {
            ExprInfo current = exprReader.getLastInfo();
            if (isWord(current, "OF")) {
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
                    current = exprReader.getLastInfo();
                    if (current != null && current.getExprType() == ExprType.COMMA) {
                        push();
                        continue;
                    }
                    break;
                }
                forUpdateStatement.setOfList(ofList);
                continue;
            }
            if (current != null && current.getExprType() == ExprType.NOWAIT) {
                forUpdateStatement.setNoWait(true);
                push();
                // NOWAIT 已终结锁定子句，后续 SQL token 交给上层解析器处理。
                return;
            }
            if (isWord(current, "SKIP")) {
                push();
                ExprInfo locked = exprReader.getLastInfo();
                if (!isWord(locked, "LOCKED")) {
                    throw syntaxError(locked, "SKIP之后需要LOCKED");
                }
                forUpdateStatement.setSkipLocked(true);
                push();
                // SKIP LOCKED 同样终结锁定子句，不能再与 NOWAIT 组合。
                return;
            }
            return;
        }
    }

    private boolean isWord(ExprInfo exprInfo, String expected) {
        return exprInfo != null
                && expected.equals(exprInfo.getInfo().toUpperCase(Locale.ROOT));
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
