package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.FromStatement;
import com.dream.antlr.smt.ListColumnStatement;
import com.dream.antlr.smt.Statement;

/**
 * UPDATE/DELETE 中不带 FROM 关键字的表引用及 JOIN 列表。
 */
public class TableReferenceExpr extends HelperExpr {
    private final FromStatement tableReference = new FromStatement();
    private final boolean allowCommaJoin;

    public TableReferenceExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        this(
                exprReader,
                () -> new AliasColumnExpr(exprReader, myFunctionFactory),
                myFunctionFactory,
                true
        );
    }

    public TableReferenceExpr(
            ExprReader exprReader,
            Helper helper,
            MyFunctionFactory myFunctionFactory,
            boolean allowCommaJoin
    ) {
        super(exprReader, helper, myFunctionFactory);
        this.allowCommaJoin = allowCommaJoin;
    }

    @Override
    protected Statement exprHelp(Statement statement) throws AntlrException {
        tableReference.setMainTable(statement);
        setExprTypes(ExprType.NATURAL, ExprType.LEFT, ExprType.RIGHT, ExprType.CROSS, ExprType.INNER, ExprType.FULL, ExprType.JOIN, ExprType.LETTER);
        if (allowCommaJoin) {
            addExprTypes(ExprType.COMMA);
        }
        addExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprCross(ExprInfo exprInfo) throws AntlrException {
        return exprJoinStart(exprInfo);
    }

    @Override
    protected Statement exprLeft(ExprInfo exprInfo) throws AntlrException {
        return exprJoinStart(exprInfo);
    }

    @Override
    protected Statement exprRight(ExprInfo exprInfo) throws AntlrException {
        return exprJoinStart(exprInfo);
    }

    @Override
    protected Statement exprNatural(ExprInfo exprInfo) throws AntlrException {
        return exprJoinStart(exprInfo);
    }

    @Override
    protected Statement exprInner(ExprInfo exprInfo) throws AntlrException {
        return exprJoinStart(exprInfo);
    }

    @Override
    protected Statement exprFull(ExprInfo exprInfo) throws AntlrException {
        return exprJoinStart(exprInfo);
    }

    @Override
    protected Statement exprJoin(ExprInfo exprInfo) throws AntlrException {
        return exprJoinStart(exprInfo);
    }

    @Override
    protected Statement exprLetter(ExprInfo exprInfo) throws AntlrException {
        if (!"STRAIGHT_JOIN".equalsIgnoreCase(exprInfo.getInfo())) {
            throw new AntlrException(
                    AntlrException.format(
                            "SQL语法错误：表引用之后需要JOIN或STRAIGHT_JOIN",
                            exprReader.getSource(),
                            exprInfo.getStart()
                    ),
                    exprReader.getSource(),
                    exprInfo.getStart()
            );
        }
        return exprJoinStart(exprInfo);
    }

    private Statement exprJoinStart(ExprInfo exprInfo) throws AntlrException {
        ListColumnExpr listColumnExpr = new ListColumnExpr(
                exprReader,
                () -> new JoinExpr(exprReader, myFunctionFactory),
                new ExprInfo(ExprType.BLANK, " "),
                myFunctionFactory
        );
        ListColumnStatement joinList =
                (ListColumnStatement) listColumnExpr.expr();
        if (joinList.getColumnList().length > 0) {
            tableReference.setJoinList(joinList);
        }
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprComma(ExprInfo exprInfo) throws AntlrException {
        push();
        ListColumnExpr listColumnExpr = new ListColumnExpr(
                exprReader,
                () -> new JoinExpr.CommaJoinExpr(exprReader, myFunctionFactory),
                new ExprInfo(ExprType.COMMA, ""),
                myFunctionFactory
        );
        tableReference.setJoinList(listColumnExpr.expr());
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    public Statement nil() {
        return tableReference;
    }
}
