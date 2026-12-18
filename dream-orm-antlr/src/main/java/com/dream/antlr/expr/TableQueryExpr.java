package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.*;

/**
 * MySQL {@code TABLE table_name [ORDER BY ...] [LIMIT ...]} 简写查询。
 */
public class TableQueryExpr extends SqlExpr {
    private final QueryStatement queryStatement = new QueryStatement();

    public TableQueryExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.LETTER);
    }

    @Override
    protected Statement exprLetter(ExprInfo exprInfo) throws AntlrException {
        if (!"TABLE".equalsIgnoreCase(exprInfo.getInfo())) {
            throw syntaxError(exprInfo, "此处需要TABLE");
        }
        push();
        if (exprReader.getLastInfo() == null) {
            throw syntaxError(null, "TABLE之后需要表名");
        }
        Statement table =
                new SymbolExpr(exprReader, myFunctionFactory).expr();
        if (table == null) {
            throw syntaxError(exprReader.getLastInfo(), "TABLE之后需要表名");
        }

        SelectStatement selectStatement = new SelectStatement();
        ListColumnStatement selectList =
                new ListColumnStatement(",");
        selectList.add(new SymbolStatement.LetterStatement("*"));
        selectStatement.setSelectList(selectList);
        queryStatement.setSelectStatement(selectStatement);

        FromStatement fromStatement = new FromStatement();
        fromStatement.setMainTable(table);
        queryStatement.setFromStatement(fromStatement);

        ExprInfo current = exprReader.getLastInfo();
        if (current != null
                && current.getExprType() == ExprType.ORDER) {
            queryStatement.setOrderStatement(
                    (OrderStatement)
                            new OrderExpr(
                                    exprReader,
                                    myFunctionFactory
                            ).expr()
            );
            current = exprReader.getLastInfo();
        }
        if (current != null
                && (current.getExprType() == ExprType.LIMIT
                || current.getExprType() == ExprType.OFFSET)) {
            queryStatement.setLimitStatement(
                    (LimitStatement)
                            new LimitExpr(
                                    exprReader,
                                    myFunctionFactory
                            ).expr()
            );
            current = exprReader.getLastInfo();
        }
        if (current != null
                && current.getExprType() != ExprType.SEMICOLON
                && current.getExprType() != ExprType.ACC) {
            throw syntaxError(
                    current,
                    "TABLE查询仅支持ORDER BY和LIMIT"
            );
        }
        return queryStatement;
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
        return queryStatement;
    }
}
