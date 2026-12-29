package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.IntervalStatement;
import com.dream.antlr.smt.Statement;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;

/**
 * INTERVAL 表达式解析器。
 * 支持标准年月日等单位和 MySQL DAY_HOUR、SECOND_MICROSECOND 等组合单位。
 */
public class IntervalExpr extends HelperExpr {
    private static final Set<String> MYSQL_UNITS = new HashSet<>(Arrays.asList(
            "MICROSECOND",
            "YEAR_MONTH",
            "DAY_HOUR",
            "HOUR_MINUTE",
            "MINUTE_SECOND",
            "DAY_MINUTE",
            "DAY_SECOND",
            "HOUR_MICROSECOND",
            "MINUTE_MICROSECOND",
            "SECOND_MICROSECOND",
            "DAY_MICROSECOND"
    ));
    private IntervalStatement intervalStatement;

    private Statement statement;

    public IntervalExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        this(
                exprReader,
                () -> new ColumnExpr(exprReader, myFunctionFactory),
                myFunctionFactory
        );
    }

    public IntervalExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
        super(exprReader, helper, myFunctionFactory);
        setExprTypes(ExprType.INTERVAL);
    }

    @Override
    protected Statement exprInterval(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprHelp(Statement statement) throws AntlrException {
        setExprTypes(ExprType.YEAR, ExprType.QUARTER, ExprType.MONTH, ExprType.WEEK, ExprType.DAY, ExprType.HOUR, ExprType.MINUTE, ExprType.SECOND, ExprType.LETTER);
        this.statement = statement;
        return expr();
    }

    @Override
    protected Statement exprLetter(ExprInfo exprInfo) throws AntlrException {
        String unit = exprInfo.getInfo().toUpperCase(Locale.ROOT);
        if (!MYSQL_UNITS.contains(unit)) {
            throw new AntlrException("SQL语法错误：不支持的INTERVAL单位" + unit);
        }
        intervalStatement = new IntervalStatement.MysqlIntervalStatement(unit);
        push();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprYear(ExprInfo exprInfo) throws AntlrException {
        intervalStatement = new IntervalStatement.YearIntervalStatement();
        push();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprQuarter(ExprInfo exprInfo) throws AntlrException {
        intervalStatement = new IntervalStatement.QuarterIntervalStatement();
        push();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprMonth(ExprInfo exprInfo) throws AntlrException {
        intervalStatement = new IntervalStatement.MonthIntervalStatement();
        push();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprWeek(ExprInfo exprInfo) throws AntlrException {
        intervalStatement = new IntervalStatement.WeekIntervalStatement();
        push();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprDay(ExprInfo exprInfo) throws AntlrException {
        intervalStatement = new IntervalStatement.DayIntervalStatement();
        push();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprHour(ExprInfo exprInfo) throws AntlrException {
        intervalStatement = new IntervalStatement.HourIntervalStatement();
        push();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprMinute(ExprInfo exprInfo) throws AntlrException {
        intervalStatement = new IntervalStatement.MinuteIntervalStatement();
        push();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprSecond(ExprInfo exprInfo) throws AntlrException {
        intervalStatement = new IntervalStatement.SecondIntervalStatement();
        push();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement nil() {
        intervalStatement.setStatement(statement);
        return intervalStatement;
    }
}
