package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.HintStatement;
import com.dream.antlr.smt.ListColumnStatement;
import com.dream.antlr.smt.SelectStatement;
import com.dream.antlr.smt.Statement;

import java.util.Locale;

/**
 * SELECT 字段列表解析器。
 * 收集 DISTINCT、MySQL 查询修饰符和 optimizer hint，再解析目标列表达式。
 */
public class SelectExpr extends HelperExpr {
    private final SelectStatement selectStatement = new SelectStatement();

    public SelectExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        this(exprReader, () -> new ListColumnExpr(exprReader, () -> new AliasColumnExpr(exprReader, myFunctionFactory),
                new ExprInfo(ExprType.COMMA, ","), myFunctionFactory), myFunctionFactory);
    }

    public SelectExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
        super(exprReader, helper, myFunctionFactory);
        setExprTypes(ExprType.SELECT);
    }

    @Override
    protected Statement exprSelect(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo current = exprReader.getLastInfo();
        if (current != null && current.getExprType() == ExprType.HINT) {
            selectStatement.setHint(new HintStatement(current.getInfo()));
            push();
        }
        setModifierTypes();
        return expr();
    }

    @Override
    protected Statement exprDistinct(ExprInfo exprInfo) throws AntlrException {
        selectStatement.setDistinct(true);
        return nextModifier();
    }

    @Override
    protected Statement exprAll(ExprInfo exprInfo) throws AntlrException {
        return nextModifier();
    }

    @Override
    protected Statement exprDistinctRow(ExprInfo exprInfo)
            throws AntlrException {
        selectStatement.setDistinct(true);
        return nextModifier();
    }

    @Override
    protected Statement exprHighPriority(ExprInfo exprInfo)
            throws AntlrException {
        return addModifier(exprInfo);
    }

    @Override
    protected Statement exprStraightJoin(ExprInfo exprInfo)
            throws AntlrException {
        return addModifier(exprInfo);
    }

    @Override
    protected Statement exprSqlSmallResult(ExprInfo exprInfo)
            throws AntlrException {
        return addModifier(exprInfo);
    }

    @Override
    protected Statement exprSqlBigResult(ExprInfo exprInfo)
            throws AntlrException {
        return addModifier(exprInfo);
    }

    @Override
    protected Statement exprSqlBufferResult(ExprInfo exprInfo)
            throws AntlrException {
        return addModifier(exprInfo);
    }

    @Override
    protected Statement exprSqlNoCache(ExprInfo exprInfo)
            throws AntlrException {
        return addModifier(exprInfo);
    }

    @Override
    protected Statement exprSqlCache(ExprInfo exprInfo)
            throws AntlrException {
        return addModifier(exprInfo);
    }

    @Override
    protected Statement exprSqlCalcFoundRows(ExprInfo exprInfo)
            throws AntlrException {
        return addModifier(exprInfo);
    }

    private Statement addModifier(ExprInfo exprInfo) throws AntlrException {
        selectStatement.addModifier(
                exprInfo.getInfo().toUpperCase(Locale.ROOT)
        );
        return nextModifier();
    }

    private Statement nextModifier() throws AntlrException {
        push();
        setModifierTypes();
        return expr();
    }

    private void setModifierTypes() {
        setExprTypes(
                ExprType.DISTINCT,
                ExprType.ALL,
                ExprType.DISTINCTROW,
                ExprType.HIGH_PRIORITY,
                ExprType.STRAIGHT_JOIN,
                ExprType.SQL_SMALL_RESULT,
                ExprType.SQL_BIG_RESULT,
                ExprType.SQL_BUFFER_RESULT,
                ExprType.SQL_NO_CACHE,
                ExprType.SQL_CACHE,
                ExprType.SQL_CALC_FOUND_ROWS,
                ExprType.HELP
        );
    }

    @Override
    public Statement nil() {
        return selectStatement;
    }

    @Override
    protected Statement exprHelp(Statement statement) throws AntlrException {
        selectStatement.setSelectList((ListColumnStatement) statement);
        setExprTypes(ExprType.NIL);
        return expr();
    }
}
