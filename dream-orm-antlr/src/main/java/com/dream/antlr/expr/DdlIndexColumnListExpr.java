package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

import java.util.ArrayList;
import java.util.List;

/**
 * DDL 索引列清单解析器。
 *
 * <p>统一解析括号内的普通列、函数表达式索引、长度参数及 ASC/DESC 排序方向，
 * 供建表约束、REFERENCES 和外层索引定义复用。</p>
 */
public final class DdlIndexColumnListExpr extends DdlSupportExpr {

    public DdlIndexColumnListExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
    }

    DdlIndexColumnListExpr(DdlSupportExpr owner) {
        super(owner);
    }

    public List<DdlStatement.IndexColumn> parse() throws AntlrException {
        ensureCurrentToken();
        expectSymbol(ExprType.LBRACE, "索引列清单缺少左括号");
        List<DdlStatement.IndexColumn> columns = new ArrayList<>();
        while (!isSymbol(ExprType.RBRACE)) {
            Statement column = null;
            Statement expression = null;
            if (isSymbol(ExprType.LBRACE)) {
                ExprInfo expressionStart = current();
                expression = parseExpressionFragment(
                        captureBalancedParentheses(),
                        expressionStart
                );
            } else {
                column = parseName();
            }
            DdlStatement.IndexColumn indexColumn =
                    new DdlStatement.IndexColumn(column);
            indexColumn.setExpression(expression);
            if (column != null && isSymbol(ExprType.LBRACE)) {
                indexColumn.setLength(captureBalancedParentheses());
            }
            if (consumeType(ExprType.ASC)) {
                indexColumn.setDirection("ASC");
            } else if (consumeType(ExprType.DESC)) {
                indexColumn.setDirection("DESC");
            }
            columns.add(indexColumn);
            if (isSymbol(ExprType.COMMA)) {
                consume();
                if (isSymbol(ExprType.RBRACE)) {
                    throw syntaxError(
                            "索引列之后不能有尾随逗号",
                            current()
                    );
                }
                continue;
            }
            if (!isSymbol(ExprType.RBRACE)) {
                throw syntaxError(
                        "索引列之间需要逗号",
                        current()
                );
            }
        }
        expectSymbol(ExprType.RBRACE, "索引列清单缺少右括号");
        if (columns.isEmpty()) {
            throw syntaxError("索引列不能为空", current());
        }
        return columns;
    }

    @Override
    protected Statement nil() {
        return null;
    }
}
