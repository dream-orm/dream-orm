package com.dream.antlr.expr;

import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

/**
 * CREATE TABLE 主体解析器。
 *
 * <p>解析临时表标记之后的 {@code IF NOT EXISTS}、表名、LIKE、显式列定义、
 * 表选项、分区方案以及 CTAS 查询。列定义、约束、选项和分区分别委托给
 * 独立解析器，避免在主解析器中混合多套语法状态。</p>
 */
final class CreateTableDdlExpr extends DdlSupportExpr {
    private final DdlStatement statement;

    CreateTableDdlExpr(
            DdlSupportExpr owner,
            DdlStatement statement
    ) {
        super(owner);
        this.statement = statement;
    }

    DdlStatement parse() throws AntlrException {
        expectType(ExprType.TABLE);
        parseIfNotExists();
        statement.setName(parseName());
        if (consumeType(ExprType.LIKE)) {
            statement.setSourceTable(parseName());
            return statement;
        }
        if (isQueryStart()) {
            statement.setQuery(parseQueryExpression());
            return statement;
        }
        boolean hasColumnList = isSymbol(ExprType.LBRACE);
        if (hasColumnList) {
            if (parseColumnList()) {
                return statement;
            }
        }
        new TableOptionsExpr(this, statement).expr();
        if (isType(ExprType.PARTITION)) {
            new PartitioningExpr(this, statement).expr();
        }
        if (isQueryStart()) {
            statement.setQuery(parseQueryExpression());
        } else if (!hasColumnList) {
            throw syntaxError(
                    "CREATE TABLE之后需要列定义、LIKE或AS SELECT",
                    current()
            );
        } else if (statement.getColumns().isEmpty()) {
            throw syntaxError("CREATE TABLE至少需要一个列定义", current());
        }
        return statement;
    }

    private void parseIfNotExists() throws AntlrException {
        if (!consumeType(ExprType.IF)) {
            return;
        }
        expectType(ExprType.NOT);
        expectType(ExprType.EXISTS);
        statement.setIfNotExists(true);
    }

    private boolean parseColumnList() throws AntlrException {
        consume();
        if (consumeType(ExprType.LIKE)) {
            statement.setSourceTable(parseName());
            expectSymbol(ExprType.RBRACE, "CREATE TABLE LIKE缺少右括号");
            return true;
        }
        while (!isSymbol(ExprType.RBRACE)) {
            if (isEnd()) {
                throw syntaxError("CREATE TABLE缺少右括号", current());
            }
            if (TableConstraintExpr.isStart(this)) {
                statement.getConstraints().add(
                        (DdlStatement.TableConstraint)
                                new TableConstraintExpr(this).expr()
                );
            } else {
                statement.getColumns().add(
                        new ColumnDefinitionExpr(
                                this,
                                false
                        ).parse()
                );
            }
            if (isSymbol(ExprType.COMMA)) {
                consume();
                if (isSymbol(ExprType.RBRACE)) {
                    throw syntaxError(
                            "列定义或约束之后不能有尾随逗号",
                            current()
                    );
                }
                continue;
            }
            if (!isSymbol(ExprType.RBRACE)) {
                throw syntaxError(
                        "列定义或约束之后需要逗号或右括号",
                        current()
                );
            }
        }
        expectSymbol(ExprType.RBRACE, "CREATE TABLE列定义缺少右括号");
        return false;
    }

    private boolean isQueryStart() {
        return isType(ExprType.SELECT)
                || isType(ExprType.WITH)
                || isType(ExprType.AS);
    }

    @Override
    protected Statement nil() {
        return statement;
    }
}
