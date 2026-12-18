package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.ListColumnStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.ValuesRowStatement;
import com.dream.antlr.smt.ValuesTableStatement;

/**
 * 表值构造器：VALUES ROW(...), ROW(...)。
 */
public class TableValueExpr extends SqlExpr {
    private final ValuesTableStatement valuesTableStatement =
            new ValuesTableStatement();

    public TableValueExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.VALUES);
    }

    @Override
    protected Statement exprValues(ExprInfo exprInfo) throws AntlrException {
        push();
        ListColumnStatement rows = new ListColumnStatement(",");
        ExprInfo current = exprReader.getLastInfo();
        while (true) {
            if (current == null
                    || (!"ROW".equalsIgnoreCase(current.getInfo())
                    && current.getExprType() != ExprType.MY_FUNCTION)) {
                throw syntaxError(current, "VALUES表构造器需要使用ROW");
            }
            if (!"ROW".equalsIgnoreCase(current.getInfo())) {
                throw syntaxError(current, "VALUES表构造器需要使用ROW");
            }
            push();
            ExprInfo open = exprReader.getLastInfo();
            if (open == null || open.getExprType() != ExprType.LBRACE) {
                throw syntaxError(open, "ROW之后需要括号");
            }
            ValuesRowStatement row = new ValuesRowStatement();
            row.setValues(new BraceExpr(exprReader, myFunctionFactory).expr());
            rows.add(row);
            current = exprReader.getLastInfo();
            if (current != null && current.getExprType() == ExprType.COMMA) {
                push();
                current = exprReader.getLastInfo();
                continue;
            }
            break;
        }
        valuesTableStatement.setRows(rows);
        return valuesTableStatement;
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
    public Statement nil() {
        return valuesTableStatement;
    }
}
