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
            current = exprReader.getLastInfo();
        }
        // 查询修饰符可以连续出现，必须完整收集后再开始解析字段列表。
        while (current != null) {
            if (current.getExprType() == ExprType.DISTINCT) {
                selectStatement.setDistinct(true);
                push();
            } else if (current.getExprType() == ExprType.ALL) {
                push();
            } else if (current.getExprType() == ExprType.DISTINCTROW) {
                selectStatement.setDistinct(true);
                push();
            } else if (current.getExprType() == ExprType.HIGH_PRIORITY
                    || current.getExprType() == ExprType.STRAIGHT_JOIN) {
                selectStatement.addModifier(
                        current.getInfo().toUpperCase(Locale.ROOT)
                );
                push();
            } else if (isSelectModifier(current)) {
                selectStatement.addModifier(
                        current.getInfo().toUpperCase(Locale.ROOT)
                );
                push();
            } else {
                break;
            }
            current = exprReader.getLastInfo();
        }
        setExprTypes(ExprType.HELP);
        return expr();
    }

    private boolean isSelectModifier(ExprInfo exprInfo) {
        if (exprInfo == null
                || exprInfo.getExprType() != ExprType.LETTER) {
            return false;
        }
        switch (exprInfo.getInfo().toUpperCase(Locale.ROOT)) {
            case "HIGH_PRIORITY":
            case "STRAIGHT_JOIN":
            case "SQL_SMALL_RESULT":
            case "SQL_BIG_RESULT":
            case "SQL_BUFFER_RESULT":
            case "SQL_NO_CACHE":
            case "SQL_CACHE":
            case "SQL_CALC_FOUND_ROWS":
                return true;
            default:
                return false;
        }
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
