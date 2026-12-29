package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

/**
 * CREATE TABLE 分区方案解析器。
 *
 * <p>使用 {@code setExprTypes(...)} 分发 RANGE、LIST、HASH、KEY 和 LINEAR
 * 分区类型，并解析分区表达式、数量及 PARTITION 定义。</p>
 */
final class PartitioningExpr extends DdlSupportExpr {
    private final DdlStatement statement;
    private boolean linear;

    PartitioningExpr(
            DdlSupportExpr owner,
            DdlStatement statement
    ) {
        super(owner);
        this.statement = statement;
        setExprTypes(ExprType.PARTITION);
    }

    @Override
    protected Statement exprPartition(ExprInfo exprInfo)
            throws AntlrException {
        push();
        setExprTypes(ExprType.BY);
        return expr();
    }

    @Override
    protected Statement exprBy(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(
                ExprType.RANGE,
                ExprType.LIST,
                ExprType.HASH,
                ExprType.KEY,
                ExprType.LINEAR
        );
        return expr();
    }

    @Override
    protected Statement exprRange(ExprInfo exprInfo)
            throws AntlrException {
        push();
        return parsePartition(
                consumeType(ExprType.COLUMNS)
                        ? "RANGE COLUMNS"
                        : "RANGE"
        );
    }

    @Override
    protected Statement exprList(ExprInfo exprInfo)
            throws AntlrException {
        push();
        return parsePartition(
                consumeType(ExprType.COLUMNS)
                        ? "LIST COLUMNS"
                        : "LIST"
        );
    }

    @Override
    protected Statement exprHash(ExprInfo exprInfo)
            throws AntlrException {
        push();
        return parsePartition(linear ? "LINEAR HASH" : "HASH");
    }

    @Override
    protected Statement exprKey(ExprInfo exprInfo)
            throws AntlrException {
        push();
        return parsePartition(linear ? "LINEAR KEY" : "KEY");
    }

    @Override
    protected Statement exprLinear(ExprInfo exprInfo)
            throws AntlrException {
        linear = true;
        push();
        setExprTypes(ExprType.HASH, ExprType.KEY);
        return expr();
    }

    private Statement parsePartition(String type) throws AntlrException {
        if (!isSymbol(ExprType.LBRACE)) {
            throw syntaxError(
                    "PARTITION BY " + type + "之后需要括号表达式",
                    current()
            );
        }
        ExprInfo expressionStart = current();
        String expressionFragment =
                captureBalancedParentheses();
        String expressionText = expressionFragment.substring(
                1,
                expressionFragment.length() - 1
        ).trim();
        Statement expression = null;
        if (!expressionText.isEmpty()) {
            expression = parseExpressionFragment(
                    expressionFragment,
                    expressionStart
            );
        } else if (!type.endsWith("KEY")) {
            throw syntaxError(
                    type + "分区表达式不能为空",
                    expressionStart
            );
        }
        String partitions = null;
        if (consumeType(ExprType.PARTITIONS)) {
            ExprInfo count = consumeToken("分区数量");
            partitions = normalizeToken(count);
            if (!isPositiveInteger(partitions)) {
                throw syntaxError(
                        "PARTITIONS之后需要正整数",
                        count
                );
            }
        }
        DdlStatement.Partitioning partitioning =
                new DdlStatement.Partitioning(
                        type,
                        expression,
                        partitions
                );
        boolean needsDefinitions =
                "RANGE".equals(type)
                        || "RANGE COLUMNS".equals(type)
                        || "LIST".equals(type)
                        || "LIST COLUMNS".equals(type);
        if (needsDefinitions) {
            if (!isSymbol(ExprType.LBRACE)) {
                throw syntaxError(
                        type + "分区需要PARTITION定义",
                        current()
                );
            }
            partitioning.setDefinitions(
                    new DdlPartitionDefinitionExpr(this)
                            .parseDefinitions()
            );
        }
        statement.setPartitioning(partitioning);
        return statement;
    }

    @Override
    public Statement nil() {
        return statement;
    }
}
