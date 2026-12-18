package com.dream.antlr.expr;

import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

/**
 * DDL 列定义解析器。
 *
 * <p>按“列名、数据类型、类型参数、列修饰”顺序读取列定义。数据类型片段
 * 交给 {@link DdlStatement.TypeDefinition} 结构化，列修饰则逐个委托给
 * {@link ColumnModifierExpr}，便于继续扩展 MySQL 列属性。</p>
 */
public final class ColumnDefinitionExpr extends DdlSupportExpr {
    private final boolean allowPosition;

    public ColumnDefinitionExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        this(exprReader, myFunctionFactory, true);
    }

    public ColumnDefinitionExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory,
            boolean allowPosition
    ) {
        super(exprReader, myFunctionFactory);
        this.allowPosition = allowPosition;
    }

    ColumnDefinitionExpr(
            DdlSupportExpr owner,
            boolean allowPosition
    ) {
        super(owner);
        this.allowPosition = allowPosition;
    }

    public DdlStatement.ColumnDefinition parse() throws AntlrException {
        ensureCurrentToken();
        Statement columnName = parseName();
        if (isEnd()
                || isSymbol(ExprType.COMMA)
                || isSymbol(ExprType.RBRACE)) {
            throw syntaxError("列定义缺少数据类型", current());
        }
        int typeStart = current().getStart();
        consume();
        while (isTypeContinuation()) {
            consume();
        }
        if (isSymbol(ExprType.LBRACE)) {
            captureBalancedParentheses();
        }
        while (isTypeContinuation()) {
            consume();
            if (isSymbol(ExprType.LBRACE)) {
                captureBalancedParentheses();
            }
        }
        DdlStatement.TypeDefinition typeDefinition =
                DdlStatement.TypeDefinition.parse(
                        normalizeFragment(typeStart, lastConsumedEnd)
                );
        DdlStatement.ColumnDefinition definition =
                new DdlStatement.ColumnDefinition(
                        columnName,
                        typeDefinition
                );
        while (!isEnd()
                && !isSymbol(ExprType.COMMA)
                && !isSymbol(ExprType.RBRACE)) {
            if (allowPosition
                    && (isType(ExprType.FIRST)
                    || isType(ExprType.AFTER))) {
                break;
            }
            new ColumnModifierExpr(this, definition).expr();
        }
        return definition;
    }

    private boolean isTypeContinuation() {
        return isType(ExprType.PRECISION)
                || isType(ExprType.VARYING)
                || isType(ExprType.WITH)
                || isType(ExprType.WITHOUT)
                || isType(ExprType.TIME)
                || isType(ExprType.ZONE);
    }

    @Override
    protected Statement nil() {
        return null;
    }
}
