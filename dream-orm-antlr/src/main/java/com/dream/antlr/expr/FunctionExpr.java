package com.dream.antlr.expr;

import com.dream.antlr.config.Constant;
import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.*;

import java.util.Locale;

/**
 * SQL 函数调用解析器。
 * 根据函数 token 分发到对应 FunctionStatement，并统一解析参数、计算函数及其可选修饰符。
 */
public class FunctionExpr extends SqlExpr {

    private Statement functionStatement;

    public FunctionExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        super(exprReader, myFunctionFactory);
        setExprTypes(Constant.FUNCTION);
    }

    @Override
    public Statement nil() {
        return functionStatement;
    }

    @Override
    protected Statement exprAscii(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.AsciiStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprCharLength(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.CharLengthStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLength(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.LengthStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprConcat(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.ConcatStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprGroupConcat(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement.GroupConcatStatement func = new FunctionStatement.GroupConcatStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, () -> new FunctionParamExpr.GroupConcatExpr(exprReader, func, myFunctionFactory), myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprFindInSet(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.FindInSetStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprCoalesce(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.CoalesceStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprConcatWs(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.ConcatWsStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprDateFormat(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.DateForMatStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprExtract(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.CastStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, () -> new ListColumnExpr(exprReader, () ->
                new FunctionParamExpr.ExtractExpr(exprReader, myFunctionFactory)
                , new ExprInfo(ExprType.COMMA, ","), myFunctionFactory), myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprStrToDate(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.StrToDateStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLcase(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.LcaseStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLower(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.LowerStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLeft(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.LeftStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprRight(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.RightStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprInstr(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.InStrStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLocate(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.LocateStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprPosition(ExprInfo exprInfo) throws AntlrException {
        functionStatement = new FunctionParamExpr.PositionExpr(
                exprReader,
                myFunctionFactory
        ).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLtrim(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.LtrimStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprRtrim(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.RtrimStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprTrim(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement.TrimStatement func =
                new FunctionStatement.TrimStatement();
        functionStatement = new FunctionParamExpr.TrimExpr(
                exprReader,
                func,
                myFunctionFactory
        ).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprRepeat(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.RepeatStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprReverse(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.ReverseStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprReplace(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.ReplaceStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprStrcmp(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.StrcmpStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprSubStr(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.SubStrStatement();
        functionStatement = new FunctionParamExpr.SubstringExpr(
                exprReader,
                func,
                myFunctionFactory
        ).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprUcase(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.UcaseStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprUpper(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.UpperStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLpad(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.LpadStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprRpad(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.RpadStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprAbs(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.AbsStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprAcos(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.AcosStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprAsin(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.AsinStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprSin(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.SinStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprAtan(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.AtanStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprAvg(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.AvgStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, () ->
                new FunctionParamExpr.DistinctAllExpr(exprReader, myFunctionFactory), myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprCeil(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.CeilStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprCeiling(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.CeilingStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprCos(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.CosStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprCot(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.CotStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprCount(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.CountStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, () ->
                new FunctionParamExpr.DistinctAllExpr(exprReader, myFunctionFactory), myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprExp(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.ExpStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprFloor(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.FloorStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLn(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.LnStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLog(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.LogStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLog2(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.Log2Statement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLog10(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.Log10Statement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprMax(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.MaxStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, () ->
                new FunctionParamExpr.DistinctAllExpr(exprReader, myFunctionFactory), myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprMin(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.MinStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, () ->
                new FunctionParamExpr.DistinctAllExpr(exprReader, myFunctionFactory), myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprMod(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.ModStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprPi(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.PiStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprPow(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.PowStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprPower(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.PowerStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprRand(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.RandStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprRound(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.RoundStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprSign(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.SignStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprSqrt(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.SqrtStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprSum(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.SumStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, () ->
                new FunctionParamExpr.DistinctAllExpr(exprReader, myFunctionFactory), myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprTan(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.TanStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprTruncate(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.TruncateStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprNow(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.NowStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprSysDate(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.SysDateStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprDateAdd(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.DateAddStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprDateSub(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.DateSubStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprCurDate(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.CurDateStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprCurrentDate(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.CurrentDateStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprCurTime(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.CurTimeStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprCurrentTime(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.CurrentTimeStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprDateDiff(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.DateDiffStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprYear(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.YearStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprMonth(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.MonthStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprUnixTimeStamp(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.UnixTimeStampStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprFromUnixTime(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.FromUnixTimeStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprDate(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.DateStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprTimeStamp(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.TimeStampStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprDay(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.DayStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprHour(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.HourStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprMinute(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.MinuteStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprSecond(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.SecondStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprDayOfYear(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.DayOfYearStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprDayOfWeek(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.DayOfWeekStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprLastDay(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.LastDayStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprQuarter(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.QuarterStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprWeekDay(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.WeekDayStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprWeekOfYear(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.WeekOfYearStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprSpace(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.SpaceStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprIf(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.IfStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprIfNull(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.IfNullStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprNullIf(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.NullIfStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprConvert(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.ConvertStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, () -> new ListColumnExpr(exprReader, () ->
                new FunctionParamExpr.ConvertExpr(exprReader, myFunctionFactory)
                , new ExprInfo(ExprType.COMMA, ","), myFunctionFactory), myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprCast(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.CastStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, () -> new ListColumnExpr(exprReader, () ->
                new FunctionParamExpr.CastExpr(exprReader, myFunctionFactory)
                , new ExprInfo(ExprType.COMMA, ","), myFunctionFactory), myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprIsNull(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.IsNullStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprRowNumber(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.RowNumberStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }


    @Override
    protected Statement exprMyFunction(ExprInfo exprInfo) throws AntlrException {
        MyFunctionStatement myFunctionStatement = myFunctionFactory.create(exprInfo.getInfo());
        MyFunctionExpr myFunctionExpr = new MyFunctionExpr(exprReader, myFunctionStatement, myFunctionFactory);
        functionStatement = myFunctionExpr.expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprToChar(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.ToCharStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprToNumber(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.ToNumberStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprToDate(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.ToDateStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprToTimeStamp(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.ToTimeStampStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprJsonExtract(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.JsonExtractStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprJsonUnquote(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.JsonUnquoteStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprJsonObject(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.JsonObjectStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprJsonArray(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.JsonArrayStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprJsonArrayAgg(ExprInfo exprInfo) throws AntlrException {
        FunctionStatement func = new FunctionStatement.JsonArrayAggStatement();
        functionStatement = new FunctionParamExpr(exprReader, func, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprJsonValue(ExprInfo exprInfo) throws AntlrException {
        functionStatement = new JsonValueExpr(exprReader, myFunctionFactory).expr();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    /**
     * 函数参数列表解析器。
     * 解析逗号分隔的表达式并写入对应 FunctionStatement。
     */
    public static class FunctionParamExpr extends HelperExpr {
        private final FunctionStatement func;

        public FunctionParamExpr(ExprReader exprReader, FunctionStatement func, MyFunctionFactory myFunctionFactory) {
            this(exprReader, func, () -> new ListColumnExpr(exprReader, () ->
                    new CompareExpr(exprReader, myFunctionFactory)
                    , new ExprInfo(ExprType.COMMA, ","), myFunctionFactory), myFunctionFactory);

        }

        public FunctionParamExpr(ExprReader exprReader, FunctionStatement func, Helper helper, MyFunctionFactory myFunctionFactory) {
            super(exprReader, helper, myFunctionFactory);
            this.func = func;
            setExprTypes(Constant.FUNCTION);

        }

        @Override
        protected Statement exprFunction(ExprInfo exprInfo) throws AntlrException {
            push();
            func.setFunctionName(exprInfo.getInfo());
            setExprTypes(ExprType.LBRACE);
            return expr();
        }

        @Override
        protected Statement exprLBrace(ExprInfo exprInfo) throws AntlrException {
            push();
            setExprTypes(ExprType.HELP, ExprType.RBRACE);
            func.setParamsStatement(new ListColumnStatement());
            return expr();
        }

        @Override
        protected Statement exprRBrace(ExprInfo exprInfo) throws AntlrException {
            setExprTypes(ExprType.NIL);
            push();
            return expr();
        }

        @Override
        public Statement nil() {
            return func;
        }

        @Override
        protected Statement exprHelp(Statement statement) throws AntlrException {
            func.setParamsStatement(statement);
            setExprTypes(ExprType.RBRACE);
            return expr();
        }

        /**
         * 函数参数前的 DISTINCT/ALL 修饰符解析器。
         */
        public static class DistinctAllExpr extends HelperExpr {
            private final ListColumnStatement listColumnStatement = new ListColumnStatement(" ");

            public DistinctAllExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
                this(exprReader, () -> new CompareExpr(exprReader, myFunctionFactory), myFunctionFactory);
            }

            public DistinctAllExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
                super(exprReader, helper, myFunctionFactory);
                setExprTypes(ExprType.DISTINCT, ExprType.ALL, ExprType.HELP);
            }

            @Override
            protected Statement exprDistinct(ExprInfo exprInfo) throws AntlrException {
                push();
                setExprTypes(ExprType.HELP);
                listColumnStatement.add(new SymbolStatement.LetterStatement("DISTINCT"));
                return expr();
            }

            @Override
            protected Statement exprAll(ExprInfo exprInfo) throws AntlrException {
                push();
                setExprTypes(ExprType.HELP);
                listColumnStatement.add(new SymbolStatement.LetterStatement("ALL"));
                return expr();
            }

            @Override
            public Statement nil() {
                return listColumnStatement;
            }

            @Override
            protected Statement exprHelp(Statement statement) throws AntlrException {
                listColumnStatement.add(statement);
                setExprTypes(ExprType.NIL);
                return expr();
            }
        }

        /**
         * CONVERT 函数参数解析器。
         * 区分目标类型转换和 MySQL CONVERT(expr USING charset) 两种形式。
         */
        public static class ConvertExpr extends HelperExpr {
            private ConvertTypeStatement convertTypeStatement;
            private Statement statement;

            public ConvertExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
                this(exprReader, () -> new CompareExpr(exprReader, myFunctionFactory), myFunctionFactory);
            }

            public ConvertExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
                super(exprReader, helper, myFunctionFactory);
            }

            @Override
            protected Statement exprComma(ExprInfo exprInfo) throws AntlrException {
                push();
                setExprTypes(ExprType.CHAR, ExprType.SIGNED, ExprType.UNSIGNED, ExprType.FLOAT, ExprType.DOUBLE, ExprType.DATE, ExprType.TIME, ExprType.DATETIME, ExprType.DECIMAL);
                return expr();
            }

            @Override
            protected Statement exprChar(ExprInfo exprInfo) throws AntlrException {
                convertTypeStatement = new ConvertTypeStatement.CharConvertStatement(statement);
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprDate(ExprInfo exprInfo) throws AntlrException {
                convertTypeStatement = new ConvertTypeStatement.DateConvertStatement(statement);
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprTime(ExprInfo exprInfo) throws AntlrException {
                convertTypeStatement = new ConvertTypeStatement.TimeConvertStatement(statement);
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprDateTime(ExprInfo exprInfo) throws AntlrException {
                convertTypeStatement = new ConvertTypeStatement.DateTimeConvertStatement(statement);
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprSigned(ExprInfo exprInfo) throws AntlrException {
                convertTypeStatement = new ConvertTypeStatement.SignedConvertStatement(statement);
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprUnSigned(ExprInfo exprInfo) throws AntlrException {
                convertTypeStatement = new ConvertTypeStatement.UnSignedConvertStatement(statement);
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprFloat(ExprInfo exprInfo) throws AntlrException {
                convertTypeStatement = new ConvertTypeStatement.FloatConvertStatement(statement);
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprDouble(ExprInfo exprInfo) throws AntlrException {
                convertTypeStatement = new ConvertTypeStatement.DoubleConvertStatement(statement);
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprDecimal(ExprInfo exprInfo) throws AntlrException {
                convertTypeStatement = new ConvertTypeStatement.DecimalConvertStatement(statement);
                push();
                setExprTypes(ExprType.LBRACE, ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprLBrace(ExprInfo exprInfo) throws AntlrException {
                BraceExpr braceExpr = new BraceExpr(exprReader, myFunctionFactory);
                BraceStatement braceStatement = (BraceStatement) braceExpr.expr();
                ((ConvertTypeStatement.DecimalConvertStatement) convertTypeStatement).setParamStatement(braceStatement);
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement nil() {
                return convertTypeStatement;
            }

            @Override
            protected Statement exprHelp(Statement statement) throws AntlrException {
                this.statement = statement;
                setExprTypes(ExprType.COMMA, ExprType.USING);
                return expr();
            }

            @Override
            protected Statement exprUsing(ExprInfo exprInfo) throws AntlrException {
                push();
                ExprInfo characterSet = exprReader.getLastInfo();
                if (characterSet == null
                        || (characterSet.getExprType() != ExprType.LETTER
                        && characterSet.getExprType() != ExprType.SINGLE_MARK)) {
                    throw new AntlrException("CONVERT USING之后需要字符集名称");
                }
                push();
                convertTypeStatement = new ConvertTypeStatement.UsingConvertStatement(
                        statement,
                        characterSet.getInfo()
                );
                setExprTypes(ExprType.NIL);
                return expr();
            }
        }

        /**
         * SUBSTRING/SUBSTR 参数解析器。
         * 同时支持逗号参数和 {@code FROM ... FOR ...} 标准写法，并统一输出参数列表 AST。
         */
        public static class SubstringExpr extends HelperExpr {
            private final FunctionStatement func;
            private ListColumnStatement paramsStatement;
            private int argumentCount;
            private boolean fromSyntax;
            private boolean forClause;

            public SubstringExpr(
                    ExprReader exprReader,
                    FunctionStatement func,
                    MyFunctionFactory myFunctionFactory
            ) {
                this(
                        exprReader,
                        func,
                        () -> new CompareExpr(exprReader, myFunctionFactory),
                        myFunctionFactory
                );
            }

            public SubstringExpr(
                    ExprReader exprReader,
                    FunctionStatement func,
                    Helper helper,
                    MyFunctionFactory myFunctionFactory
            ) {
                super(exprReader, helper, myFunctionFactory);
                this.func = func;
                setExprTypes(ExprType.SUBSTR, ExprType.SUBSTRING);
            }

            @Override
            protected Statement exprSubStr(ExprInfo exprInfo)
                    throws AntlrException {
                push();
                func.setFunctionName(exprInfo.getInfo());
                setExprTypes(ExprType.LBRACE);
                return expr();
            }

            @Override
            protected Statement exprLBrace(ExprInfo exprInfo)
                    throws AntlrException {
                push();
                paramsStatement = new ListColumnStatement(",");
                func.setParamsStatement(paramsStatement);
                setExprTypes(ExprType.HELP);
                return expr();
            }

            @Override
            protected Statement exprHelp(Statement statement)
                    throws AntlrException {
                paramsStatement.add(statement);
                argumentCount++;
                if (forClause) {
                    setExprTypes(ExprType.RBRACE);
                } else if (fromSyntax) {
                    if (argumentCount == 2) {
                        setExprTypes(
                                ExprType.FOR,
                                ExprType.RBRACE
                        );
                    } else {
                        setExprTypes(ExprType.RBRACE);
                    }
                } else if (argumentCount == 1) {
                    setExprTypes(
                            ExprType.COMMA,
                            ExprType.FROM,
                            ExprType.RBRACE
                    );
                } else if (argumentCount < 3) {
                    setExprTypes(
                            ExprType.COMMA,
                            ExprType.RBRACE
                    );
                } else {
                    setExprTypes(ExprType.RBRACE);
                }
                return expr();
            }

            @Override
            protected Statement exprComma(ExprInfo exprInfo)
                    throws AntlrException {
                if (fromSyntax || argumentCount >= 3) {
                    throw syntaxError(
                            "SUBSTRING参数不能混用逗号与FROM语法",
                            exprInfo
                    );
                }
                push();
                setExprTypes(ExprType.HELP);
                return expr();
            }

            @Override
            protected Statement exprFrom(ExprInfo exprInfo)
                    throws AntlrException {
                if (fromSyntax || argumentCount != 1) {
                    throw syntaxError(
                            "SUBSTRING的FROM位置不合法",
                            exprInfo
                    );
                }
                fromSyntax = true;
                push();
                setExprTypes(ExprType.HELP);
                return expr();
            }

            @Override
            protected Statement exprFor(ExprInfo exprInfo)
                    throws AntlrException {
                if (!fromSyntax || argumentCount != 2) {
                    throw syntaxError(
                            "SUBSTRING的FOR位置不合法",
                            exprInfo
                    );
                }
                forClause = true;
                push();
                setExprTypes(ExprType.HELP);
                return expr();
            }

            @Override
            protected Statement exprRBrace(ExprInfo exprInfo)
                    throws AntlrException {
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            public Statement nil() {
                return func;
            }

            private AntlrException syntaxError(
                    String message,
                    ExprInfo exprInfo
            ) {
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
        }

        /**
         * MySQL TRIM 参数解析器。
         * 支持普通参数形式以及 {@code [BOTH|LEADING|TRAILING] [remstr] FROM str} 写法。
         */
        public static class TrimExpr extends SqlExpr {
            private final FunctionStatement.TrimStatement trimStatement;

            public TrimExpr(
                    ExprReader exprReader,
                    FunctionStatement.TrimStatement trimStatement,
                    MyFunctionFactory myFunctionFactory
            ) {
                super(exprReader, myFunctionFactory);
                this.trimStatement = trimStatement;
                setExprTypes(ExprType.TRIM);
            }

            @Override
            protected Statement exprTrim(ExprInfo exprInfo)
                    throws AntlrException {
                trimStatement.setFunctionName(exprInfo.getInfo());
                push();
                expect(ExprType.LBRACE, "TRIM之后需要括号");
                push();

                String mode = null;
                ExprType currentType = currentType();
                if (currentType == ExprType.BOTH
                        || currentType == ExprType.LEADING
                        || currentType == ExprType.TRAILING) {
                    mode = upper(exprReader.getLastInfo());
                    push();
                }

                Statement first = null;
                if (!isType(ExprType.FROM)) {
                    first = new CompareExpr(
                            exprReader,
                            myFunctionFactory
                    ).expr();
                }

                if (isType(ExprType.FROM)) {
                    if (mode == null) {
                        mode = "BOTH";
                    }
                    push();
                    trimStatement.setMode(mode);
                    trimStatement.setRemoval(first);
                    trimStatement.setSource(
                            new CompareExpr(
                                    exprReader,
                                    myFunctionFactory
                            ).expr()
                    );
                } else if (mode != null) {
                    throw syntaxError(
                            "TRIM方向之后需要使用FROM",
                            exprReader.getLastInfo()
                    );
                } else {
                    ListColumnStatement params =
                            new ListColumnStatement(",");
                    params.add(first);
                    while (isType(ExprType.COMMA)) {
                        push();
                        params.add(
                                new CompareExpr(
                                        exprReader,
                                        myFunctionFactory
                                ).expr()
                        );
                    }
                    trimStatement.setParamsStatement(params);
                }

                expect(ExprType.RBRACE, "TRIM缺少右括号");
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            public Statement nil() {
                return trimStatement;
            }

            private ExprType currentType() {
                ExprInfo current = exprReader.getLastInfo();
                return current == null ? null : current.getExprType();
            }

            private boolean isType(ExprType type) {
                return currentType() == type;
            }

            private String upper(ExprInfo exprInfo) {
                return exprInfo == null
                        ? ""
                        : exprInfo.getInfo().toUpperCase(Locale.ROOT);
            }

            private void expect(ExprType type, String message)
                    throws AntlrException {
                if (!isType(type)) {
                    throw syntaxError(message, exprReader.getLastInfo());
                }
            }

            private AntlrException syntaxError(
                    String message,
                    ExprInfo exprInfo
            ) {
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
        }

        /**
         * POSITION(substr IN str) 参数解析器。
         * 将结果归一化为 LOCATE 参数 AST，便于各目标方言转换。
         */
        public static class PositionExpr extends SqlExpr {
            private final FunctionStatement.LocateStatement locateStatement =
                    new FunctionStatement.LocateStatement();
            private Statement needle;

            public PositionExpr(
                    ExprReader exprReader,
                    MyFunctionFactory myFunctionFactory
            ) {
                super(exprReader, myFunctionFactory);
                setExprTypes(ExprType.POSITION);
            }

            @Override
            protected Statement exprPosition(ExprInfo exprInfo)
                    throws AntlrException {
                locateStatement.setFunctionName(exprInfo.getInfo());
                push();
                expect(ExprType.LBRACE, "POSITION之后需要括号");
                push();
                needle = new OperExpr(
                        exprReader,
                        myFunctionFactory
                ).expr();
                setExprTypes(ExprType.IN);
                return expr();
            }

            @Override
            protected Statement exprIn(ExprInfo exprInfo)
                    throws AntlrException {
                push();
                Statement source = new CompareExpr(
                        exprReader,
                        myFunctionFactory
                ).expr();
                ListColumnStatement params =
                        new ListColumnStatement(",");
                params.add(needle);
                params.add(source);
                locateStatement.setParamsStatement(params);
                setExprTypes(ExprType.RBRACE);
                return expr();
            }

            @Override
            protected Statement exprRBrace(ExprInfo exprInfo)
                    throws AntlrException {
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            public Statement nil() {
                return locateStatement;
            }

            private void expect(ExprType type, String message)
                    throws AntlrException {
                ExprInfo current = exprReader.getLastInfo();
                if (current == null || current.getExprType() != type) {
                    throw new AntlrException(
                            "SQL语法错误：" + message
                    );
                }
            }
        }

        /**
         * CAST 函数参数解析器。
         * 解析源表达式和标准 SQL 类型，并额外支持 CAST(... AS JSON)。
         */
        public static class CastExpr extends HelperExpr {
            private CastTypeStatement castTypeStatement;
            private Statement statement;

            public CastExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
                this(exprReader, () -> new CompareExpr(exprReader, myFunctionFactory), myFunctionFactory);
            }

            public CastExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
                super(exprReader, helper, myFunctionFactory);
            }

            @Override
            protected Statement exprAs(ExprInfo exprInfo) throws AntlrException {
                push();
                setExprTypes(
                        ExprType.CHAR,
                        ExprType.SIGNED,
                        ExprType.UNSIGNED,
                        ExprType.FLOAT,
                        ExprType.DOUBLE,
                        ExprType.DATE,
                        ExprType.TIME,
                        ExprType.DATETIME,
                        ExprType.DECIMAL,
                        ExprType.JSON,
                        ExprType.LETTER
                );
                return expr();
            }

            @Override
            protected Statement exprLetter(ExprInfo exprInfo) throws AntlrException {
                throw new AntlrException("CAST不支持类型：" + exprInfo.getInfo());
            }

            @Override
            protected Statement exprJson(ExprInfo exprInfo) throws AntlrException {
                castTypeStatement = new CastTypeStatement.JsonCastStatement(statement);
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprChar(ExprInfo exprInfo) throws AntlrException {
                castTypeStatement = new CastTypeStatement.CharCastStatement(statement);
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprDate(ExprInfo exprInfo) throws AntlrException {
                castTypeStatement = new CastTypeStatement.DateCastStatement(statement);
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprTime(ExprInfo exprInfo) throws AntlrException {
                castTypeStatement = new CastTypeStatement.TimeCastStatement(statement);
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprDateTime(ExprInfo exprInfo) throws AntlrException {
                castTypeStatement = new CastTypeStatement.DateTimeCastStatement(statement);
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprSigned(ExprInfo exprInfo) throws AntlrException {
                castTypeStatement = new CastTypeStatement.SignedCastStatement(statement);
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprUnSigned(ExprInfo exprInfo) throws AntlrException {
                castTypeStatement = new CastTypeStatement.UnSignedCastStatement(statement);
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprFloat(ExprInfo exprInfo) throws AntlrException {
                castTypeStatement = new CastTypeStatement.FloatCastStatement(statement);
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprDouble(ExprInfo exprInfo) throws AntlrException {
                castTypeStatement = new CastTypeStatement.DoubleCastStatement(statement);
                push();
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprDecimal(ExprInfo exprInfo) throws AntlrException {
                castTypeStatement = new CastTypeStatement.DecimalCastStatement(statement);
                push();
                setExprTypes(ExprType.LBRACE, ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprLBrace(ExprInfo exprInfo) throws AntlrException {
                BraceExpr braceExpr = new BraceExpr(exprReader, myFunctionFactory);
                BraceStatement braceStatement = (BraceStatement) braceExpr.expr();
                ((CastTypeStatement.DecimalCastStatement) castTypeStatement).setParamStatement(braceStatement);
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement nil() {
                return castTypeStatement;
            }

            @Override
            protected Statement exprHelp(Statement statement) throws AntlrException {
                this.statement = statement;
                setExprTypes(ExprType.AS);
                return expr();
            }
        }

        /**
         * GROUP_CONCAT 参数、排序和分隔符解析器。
         */
        public static class GroupConcatExpr extends HelperExpr {
            private FunctionStatement.GroupConcatStatement groupConcatStatement;

            public GroupConcatExpr(ExprReader exprReader, FunctionStatement.GroupConcatStatement groupConcatStatement, MyFunctionFactory myFunctionFactory) {
                this(exprReader, () -> new ListColumnExpr(exprReader, new ExprInfo(ExprType.COMMA, ","), myFunctionFactory), groupConcatStatement, myFunctionFactory);
            }

            public GroupConcatExpr(ExprReader exprReader, Helper helper, FunctionStatement.GroupConcatStatement groupConcatStatement, MyFunctionFactory myFunctionFactory) {
                super(exprReader, helper, myFunctionFactory);
                setExprTypes(ExprType.DISTINCT, ExprType.ALL, ExprType.HELP);
                this.groupConcatStatement = groupConcatStatement;
            }

            @Override
            protected Statement exprDistinct(ExprInfo exprInfo) throws AntlrException {
                push();
                setExprTypes(ExprType.HELP);
                groupConcatStatement.setDistinct(true);
                return expr();
            }

            @Override
            protected Statement exprAll(ExprInfo exprInfo) throws AntlrException {
                push();
                setExprTypes(ExprType.HELP);
                groupConcatStatement.setAll(true);
                return expr();
            }

            @Override
            protected Statement exprOrder(ExprInfo exprInfo) throws AntlrException {
                OrderExpr orderExpr = new OrderExpr(exprReader, myFunctionFactory);
                groupConcatStatement.setOrder(orderExpr.expr());
                setExprTypes(ExprType.SEPARATOR, ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement exprSeparator(ExprInfo exprInfo) throws AntlrException {
                push();
                ColumnExpr columnExpr = new ColumnExpr(exprReader, myFunctionFactory);
                groupConcatStatement.setSeparator(columnExpr.expr());
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            public Statement nil() {
                return groupConcatStatement.getParamsStatement();
            }

            @Override
            protected Statement exprHelp(Statement statement) throws AntlrException {
                groupConcatStatement.setParamsStatement(statement);
                setExprTypes(ExprType.ORDER, ExprType.SEPARATOR, ExprType.NIL);
                return expr();
            }
        }

        /**
         * EXTRACT(unit FROM expr) 单位与源表达式解析器。
         */
        public static class ExtractExpr extends HelperExpr {
            private FunctionStatement.ExtractStatement extractStatement;

            public ExtractExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
                this(exprReader, () -> new CompareExpr(exprReader, myFunctionFactory), myFunctionFactory);
            }

            public ExtractExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
                super(exprReader, helper, myFunctionFactory);
                setExprTypes(ExprType.YEAR, ExprType.QUARTER, ExprType.MONTH, ExprType.WEEK, ExprType.DAY, ExprType.HOUR, ExprType.MINUTE, ExprType.SECOND);
            }

            @Override
            protected Statement exprYear(ExprInfo exprInfo) throws AntlrException {
                extractStatement = new FunctionStatement.ExtractStatement.YearExtractStatement();
                push();
                setExprTypes(ExprType.FROM);
                return expr();
            }

            @Override
            protected Statement exprQuarter(ExprInfo exprInfo) throws AntlrException {
                extractStatement = new FunctionStatement.ExtractStatement.QuarterExtractStatement();
                push();
                setExprTypes(ExprType.FROM);
                return expr();
            }

            @Override
            protected Statement exprMonth(ExprInfo exprInfo) throws AntlrException {
                extractStatement = new FunctionStatement.ExtractStatement.MonthExtractStatement();
                push();
                setExprTypes(ExprType.FROM);
                return expr();
            }

            @Override
            protected Statement exprWeek(ExprInfo exprInfo) throws AntlrException {
                extractStatement = new FunctionStatement.ExtractStatement.WeekExtractStatement();
                push();
                setExprTypes(ExprType.FROM);
                return expr();
            }

            @Override
            protected Statement exprDay(ExprInfo exprInfo) throws AntlrException {
                extractStatement = new FunctionStatement.ExtractStatement.DayExtractStatement();
                push();
                setExprTypes(ExprType.FROM);
                return expr();
            }

            @Override
            protected Statement exprHour(ExprInfo exprInfo) throws AntlrException {
                extractStatement = new FunctionStatement.ExtractStatement.HourExtractStatement();
                push();
                setExprTypes(ExprType.FROM);
                return expr();
            }

            @Override
            protected Statement exprMinute(ExprInfo exprInfo) throws AntlrException {
                extractStatement = new FunctionStatement.ExtractStatement.MinuteExtractStatement();
                push();
                setExprTypes(ExprType.FROM);
                return expr();
            }

            @Override
            protected Statement exprSecond(ExprInfo exprInfo) throws AntlrException {
                extractStatement = new FunctionStatement.ExtractStatement.SecondExtractStatement();
                push();
                setExprTypes(ExprType.FROM);
                return expr();
            }

            @Override
            protected Statement exprFrom(ExprInfo exprInfo) throws AntlrException {
                push();
                setExprTypes(ExprType.HELP);
                return expr();
            }

            @Override
            protected Statement exprHelp(Statement statement) throws AntlrException {
                this.extractStatement.setStatement(statement);
                setExprTypes(ExprType.NIL);
                return expr();
            }

            @Override
            protected Statement nil() {
                return extractStatement;
            }
        }
    }

    /**
     * 普通函数名和参数列表解析器。
     * 为没有专用语法节点的函数生成通用 FunctionStatement。
     */
    public static class MyFunctionExpr extends HelperExpr {
        private MyFunctionStatement myFunctionStatement;

        public MyFunctionExpr(ExprReader exprReader, MyFunctionStatement myFunctionStatement, MyFunctionFactory myFunctionFactory) {
            super(exprReader, myFunctionStatement.getHelper(exprReader), myFunctionFactory);
            this.myFunctionStatement = myFunctionStatement;
            setExprTypes(ExprType.MY_FUNCTION);
        }

        @Override
        protected Statement exprMyFunction(ExprInfo exprInfo) throws AntlrException {
            push();
            setExprTypes(ExprType.LBRACE);
            return expr();
        }

        @Override
        protected Statement exprLBrace(ExprInfo exprInfo) throws AntlrException {
            push();
            setExprTypes(ExprType.HELP, ExprType.RBRACE);
            return expr();
        }

        @Override
        protected Statement exprHelp(Statement statement) throws AntlrException {
            myFunctionStatement.setParamsStatement(statement);
            setExprTypes(ExprType.RBRACE);
            return expr();
        }

        @Override
        protected Statement exprRBrace(ExprInfo exprInfo) throws AntlrException {
            push();
            setExprTypes(ExprType.NIL);
            return expr();
        }

        @Override
        protected Statement nil() {
            return myFunctionStatement;
        }
    }
}
