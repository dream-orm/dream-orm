package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.*;

import java.util.Locale;

/**
 * UPDATE 语句解析器。
 * 覆盖 MySQL 修饰符、多表 JOIN、SET 赋值、WHERE、ORDER BY 和 LIMIT。
 */
public class UpdateExpr extends HelperExpr {
    private final UpdateStatement updateStatement = new UpdateStatement();

    public UpdateExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        this(exprReader, () -> new AliasColumnExpr(exprReader, myFunctionFactory), myFunctionFactory);
    }

    public UpdateExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
        super(exprReader, helper, myFunctionFactory);
        setExprTypes(ExprType.UPDATE);
    }

    @Override
    protected Statement exprUpdate(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo current = exprReader.getLastInfo();
        if (current != null && current.getExprType() == ExprType.HINT) {
            updateStatement.setHint(new HintStatement(current.getInfo()));
            push();
            current = exprReader.getLastInfo();
        }
        while (current != null) {
            if (isWord(current, "LOW_PRIORITY")) {
                updateStatement.setLowPriority(true);
                push();
                current = exprReader.getLastInfo();
            } else if (current.getExprType() == ExprType.IGNORE) {
                updateStatement.setIgnore(true);
                push();
                current = exprReader.getLastInfo();
            } else {
                break;
            }
        }
        FromStatement tableReferences = (FromStatement) new TableReferenceExpr(
                exprReader,
                myFunctionFactory
        ).expr();
        updateStatement.setTable(tableReferences.getMainTable());
        updateStatement.setJoinList(tableReferences.getJoinList());
        setExprTypes(ExprType.SET);
        return expr();
    }

    private boolean isWord(ExprInfo exprInfo, String word) {
        return exprInfo != null
                && word.equals(exprInfo.getInfo().toUpperCase(Locale.ROOT));
    }


    @Override
    protected Statement exprSet(ExprInfo exprInfo) throws AntlrException {
        push();
        ListColumnExpr listColumnExpr = new ListColumnExpr(exprReader, new ExprInfo(ExprType.COMMA, ","), myFunctionFactory);
        Statement assignments = listColumnExpr.expr();
        if (assignments instanceof ListColumnStatement
                && ((ListColumnStatement) assignments)
                .getColumnList().length == 0) {
            throw syntaxError("UPDATE SET之后需要赋值");
        }
        updateStatement.setConditionList(assignments);
        setExprTypes(ExprType.WHERE, ExprType.ORDER, ExprType.LIMIT, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprWhere(ExprInfo exprInfo) throws AntlrException {
        WhereExpr whereExpr = new WhereExpr(exprReader, myFunctionFactory);
        Statement statement = whereExpr.expr();
        updateStatement.setWhere(statement);
        setExprTypes(ExprType.ORDER, ExprType.LIMIT, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprOrder(ExprInfo exprInfo) throws AntlrException {
        OrderStatement orderStatement =
                (OrderStatement) new OrderExpr(exprReader, myFunctionFactory).expr();
        updateStatement.setOrder(orderStatement);
        setExprTypes(ExprType.LIMIT, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLimit(ExprInfo exprInfo) throws AntlrException {
        LimitStatement limitStatement =
                (LimitStatement) new LimitExpr(exprReader, myFunctionFactory).expr();
        updateStatement.setLimit(limitStatement);
        setExprTypes(ExprType.NIL);
        return expr();
    }

    private AntlrException syntaxError(String message) {
        ExprInfo exprInfo = exprReader.getLastInfo();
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
        return updateStatement;
    }

    @Override
    protected Statement exprHelp(Statement statement) throws AntlrException {
        updateStatement.setTable(statement);
        setExprTypes(ExprType.SET);
        return expr();
    }
}
