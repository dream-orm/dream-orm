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
 * DDL 分区名与分区定义解析器。
 *
 * <p>处理维护语句中的分区名列表，以及
 * {@code PARTITION p VALUES LESS THAN / IN (...)} 定义。分区值表达式复用
 * DDL 表达式片段解析能力，最终统一生成 {@link DdlStatement.PartitionDefinition}。</p>
 */
public final class DdlPartitionDefinitionExpr extends DdlSupportExpr {

    public DdlPartitionDefinitionExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
    }

    DdlPartitionDefinitionExpr(DdlSupportExpr owner) {
        super(owner);
    }

    public List<Statement> parsePartitionNameList()
            throws AntlrException {
        ensureCurrentToken();
        List<Statement> names = new ArrayList<>();
        names.add(parseName());
        while (isSymbol(ExprType.COMMA)) {
            ExprInfo next = exprReader.next();
            if (isAlterClauseStart(next)) {
                break;
            }
            consume();
            names.add(parseName());
        }
        return names;
    }

    public List<Statement> parsePartitionNameListUntil(ExprType terminator)
            throws AntlrException {
        ensureCurrentToken();
        List<Statement> names = new ArrayList<>();
        names.add(parseName());
        while (!isSymbol(terminator)) {
            expectSymbol(ExprType.COMMA, "分区名之间需要逗号");
            names.add(parseName());
        }
        return names;
    }

    public List<DdlStatement.PartitionDefinition> parseDefinitions()
            throws AntlrException {
        ensureCurrentToken();
        expectSymbol(ExprType.LBRACE, "分区定义缺少左括号");
        List<DdlStatement.PartitionDefinition> definitions =
                new ArrayList<>();
        String expectedClause = null;
        while (!isSymbol(ExprType.RBRACE)) {
            if (isEnd()) {
                throw syntaxError("分区定义缺少右括号", current());
            }
            expectType(ExprType.PARTITION);
            Statement name = parseName();
            expectType(ExprType.VALUES);
            String clauseType;
            if (consumeType(ExprType.LESS)) {
                expectType(ExprType.THAN);
                clauseType = "LESS_THAN";
            } else if (consumeType(ExprType.IN)) {
                clauseType = "IN";
            } else {
                throw syntaxError(
                        "VALUES之后需要LESS THAN或IN",
                        current()
                );
            }
            if (expectedClause != null
                    && !expectedClause.equals(clauseType)) {
                throw syntaxError(
                        "同一条分区语句中的VALUES子句必须一致",
                        current()
                );
            }
            expectedClause = clauseType;
            DdlStatement.PartitionDefinition definition =
                    new DdlStatement.PartitionDefinition(
                            name,
                            clauseType
                    );
            if (consumeType(ExprType.MAXVALUE)) {
                if (!"LESS_THAN".equals(clauseType)) {
                    throw syntaxError(
                            "只有RANGE分区可以使用MAXVALUE",
                            current()
                    );
                }
                definition.setMaxValue(true);
            } else {
                definition.setValues(parseExpressionList());
            }
            definitions.add(definition);
            if (isSymbol(ExprType.COMMA)) {
                consume();
                if (isSymbol(ExprType.RBRACE)) {
                    throw syntaxError(
                            "分区定义之后不能有尾随逗号",
                            current()
                    );
                }
                continue;
            }
            if (!isSymbol(ExprType.RBRACE)) {
                throw syntaxError(
                        "分区定义之间需要逗号",
                        current()
                );
            }
        }
        expectSymbol(ExprType.RBRACE, "分区定义缺少右括号");
        if (definitions.isEmpty()) {
            throw syntaxError("分区列表不能为空", current());
        }
        return definitions;
    }

    private List<Statement> parseExpressionList() throws AntlrException {
        expectSymbol(ExprType.LBRACE, "表达式列表缺少左括号");
        List<Statement> expressions = new ArrayList<>();
        while (!isSymbol(ExprType.RBRACE)) {
            if (isEnd()) {
                throw syntaxError("表达式列表缺少右括号", current());
            }
            ExprInfo startToken = current();
            int start = startToken.getStart();
            int depth = 0;
            while (!isEnd()) {
                if (isSymbol(ExprType.LBRACE)) {
                    depth++;
                    consume();
                } else if (isSymbol(ExprType.RBRACE)) {
                    if (depth == 0) {
                        break;
                    }
                    depth--;
                    consume();
                } else if (depth == 0 && isSymbol(ExprType.COMMA)) {
                    break;
                } else {
                    consume();
                }
            }
            String fragment = rawFragment(start, lastConsumedEnd);
            expressions.add(
                    parseExpressionFragment(fragment, startToken)
            );
            if (isSymbol(ExprType.COMMA)) {
                consume();
                if (isSymbol(ExprType.RBRACE)) {
                    throw syntaxError(
                            "表达式列表不能有尾随逗号",
                            current()
                    );
                }
                continue;
            }
            if (!isSymbol(ExprType.RBRACE)) {
                throw syntaxError(
                        "表达式列表元素之间需要逗号",
                        current()
                );
            }
        }
        expectSymbol(ExprType.RBRACE, "表达式列表缺少右括号");
        if (expressions.isEmpty()) {
            throw syntaxError("表达式列表不能为空", current());
        }
        return expressions;
    }

    private boolean isAlterClauseStart(ExprInfo exprInfo) {
        if (exprInfo == null) {
            return false;
        }
        switch (exprInfo.getExprType()) {
            case ADD:
            case ALTER:
            case CHANGE:
            case CONVERT:
            case DROP:
            case MODIFY:
            case REORGANIZE:
            case RENAME:
            case TRUNCATE:
            case ALGORITHM:
            case LOCK:
            case ENGINE:
            case AUTO_INCREMENT:
            case COMMENT:
            case ROW_FORMAT:
            case CHARSET:
            case DEFAULT:
            case CHARACTER:
            case COLLATE:
                return true;
            default:
                return false;
        }
    }

    @Override
    protected Statement nil() {
        return null;
    }
}
