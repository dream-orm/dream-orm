package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.*;

import java.util.Locale;

/**
 * DELETE 语句解析器。
 * 覆盖 MySQL 单表、多表、FROM/USING、分区表、修饰符、排序和 LIMIT 删除形式。
 */
public class DeleteExpr extends HelperExpr {
    private final DeleteStatement deleteStatement = new DeleteStatement();

    public DeleteExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        this(exprReader, () -> new SymbolExpr(exprReader, myFunctionFactory), myFunctionFactory);
    }

    public DeleteExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
        super(exprReader, helper, myFunctionFactory);
        setExprTypes(ExprType.DELETE);
    }

    @Override
    protected Statement exprDelete(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo current = exprReader.getLastInfo();
        if (current != null && current.getExprType() == ExprType.HINT) {
            deleteStatement.setHint(new HintStatement(current.getInfo()));
            push();
            current = exprReader.getLastInfo();
        }
        while (current != null) {
            if (isWord(current, "LOW_PRIORITY")) {
                deleteStatement.setLowPriority(true);
                push();
                current = exprReader.getLastInfo();
            } else if (isWord(current, "QUICK")) {
                deleteStatement.setQuick(true);
                push();
                current = exprReader.getLastInfo();
            } else if (current.getExprType() == ExprType.IGNORE) {
                deleteStatement.setIgnore(true);
                push();
                current = exprReader.getLastInfo();
            } else {
                break;
            }
        }
        if (current != null && current.getExprType() == ExprType.FROM) {
            // 'DELETE FROM ...' 既可能是单表删除，也可能是 'DELETE FROM targets USING ...'。
            push();
            Statement firstTarget = new SymbolExpr(exprReader, myFunctionFactory).expr();
            firstTarget = parseTablePartition(firstTarget);
            ExprInfo afterTarget = exprReader.getLastInfo();
            if (afterTarget != null
                    && (afterTarget.getExprType() == ExprType.COMMA
                    || afterTarget.getExprType() == ExprType.USING)) {
                ListColumnStatement targets = parseTargets(firstTarget);
                afterTarget = exprReader.getLastInfo();
                if (afterTarget == null
                        || afterTarget.getExprType() != ExprType.USING) {
                    throw syntaxError(afterTarget, "多表DELETE需要使用USING");
                }
                push();
                setMultiTableDelete(
                        targets,
                        parseTableReferences(),
                        true
                );
            } else {
                deleteStatement.setTable(parseOptionalAlias(firstTarget));
                setExprTypes(
                        ExprType.WHERE,
                        ExprType.ORDER,
                        ExprType.LIMIT,
                        ExprType.NIL
                );
                return expr();
            }
        } else {
            // 'DELETE target[, target] FROM ...' 是另一种多表删除形式。
            Statement firstTarget = new SymbolExpr(exprReader, myFunctionFactory).expr();
            firstTarget = parseTablePartition(firstTarget);
            ListColumnStatement targets = parseTargets(firstTarget);
            ExprInfo from = exprReader.getLastInfo();
            if (from == null || from.getExprType() != ExprType.FROM) {
                throw syntaxError(from, "多表DELETE需要使用FROM");
            }
            push();
            setMultiTableDelete(
                    targets,
                    parseTableReferences(),
                    false
            );
        }
        setExprTypes(ExprType.WHERE, ExprType.NIL);
        return expr();
    }

    private Statement parseTablePartition(Statement table) throws AntlrException {
        ExprInfo current = exprReader.getLastInfo();
        if (current == null || current.getExprType() != ExprType.PARTITION) {
            return table;
        }
        push();
        TablePartitionStatement tablePartitionStatement =
                new TablePartitionStatement();
        tablePartitionStatement.setTable(table);
        tablePartitionStatement.setPartitions(
                new BraceExpr(exprReader, myFunctionFactory).expr()
        );
        return tablePartitionStatement;
    }

    private boolean isWord(ExprInfo exprInfo, String word) {
        return exprInfo != null
                && word.equals(exprInfo.getInfo().toUpperCase(Locale.ROOT));
    }

    private void setMultiTableDelete(
            ListColumnStatement targets,
            FromStatement references,
            boolean usingSyntax
    ) {
        deleteStatement.setTargetList(targets);
        deleteStatement.setTableReferences(references);
        deleteStatement.setUsingSyntax(usingSyntax);
        deleteStatement.setTable(references.getMainTable());
    }

    private ListColumnStatement parseTargets(Statement firstTarget) throws AntlrException {
        ListColumnStatement targets = new ListColumnStatement(",");
        targets.add(firstTarget);
        ExprInfo current = exprReader.getLastInfo();
        while (current != null && current.getExprType() == ExprType.COMMA) {
            push();
            targets.add(new SymbolExpr(exprReader, myFunctionFactory).expr());
            current = exprReader.getLastInfo();
        }
        return targets;
    }

    private Statement parseOptionalAlias(Statement table) throws AntlrException {
        ExprInfo current = exprReader.getLastInfo();
        if (current == null) {
            return table;
        }
        boolean explicitAlias = current.getExprType() == ExprType.AS;
        if (!explicitAlias
                && current.getExprType() != ExprType.LETTER
                && current.getExprType() != ExprType.SINGLE_MARK) {
            return table;
        }
        if (explicitAlias) {
            push();
            current = exprReader.getLastInfo();
            if (current != null
                    && current.getExprType() != ExprType.LETTER
                    && current.getExprType() != ExprType.SINGLE_MARK) {
                throw syntaxError(current, "AS之后需要合法表别名");
            }
        }
        Statement alias = new SymbolExpr(exprReader, myFunctionFactory).expr();
        AliasStatement aliasStatement = new AliasStatement();
        aliasStatement.setColumn(table);
        aliasStatement.setAlias(alias);
        aliasStatement.setShowAlias(explicitAlias);
        return aliasStatement;
    }

    private FromStatement parseTableReferences() throws AntlrException {
        return (FromStatement) new TableReferenceExpr(
                exprReader,
                myFunctionFactory
        ).expr();
    }

    @Override
    protected Statement exprWhere(ExprInfo exprInfo) throws AntlrException {
        WhereExpr whereExpr = new WhereExpr(exprReader, myFunctionFactory);
        Statement statement = whereExpr.expr();
        deleteStatement.setWhere(statement);
        setExprTypes(ExprType.ORDER, ExprType.LIMIT, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprOrder(ExprInfo exprInfo) throws AntlrException {
        OrderStatement orderStatement =
                (OrderStatement) new OrderExpr(exprReader, myFunctionFactory).expr();
        deleteStatement.setOrder(orderStatement);
        setExprTypes(ExprType.LIMIT, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLimit(ExprInfo exprInfo) throws AntlrException {
        LimitStatement limitStatement =
                (LimitStatement) new LimitExpr(exprReader, myFunctionFactory).expr();
        deleteStatement.setLimit(limitStatement);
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
    public Statement nil() {
        return deleteStatement;
    }

    @Override
    protected Statement exprHelp(Statement statement) throws AntlrException {
        return deleteStatement;
    }
}
