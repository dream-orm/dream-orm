package com.dream.antlr.sql;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.Handler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.*;

import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.List;
import java.util.Queue;

/**
 * 方言翻译顶层入口。
 * 负责应用 SQL 处理器、按 AST 类型分发渲染，并提供所有目标库共用的基础输出规则。
 */
public abstract class ToSQL {

    public abstract String getName();

    protected abstract String before(Statement statement);

    protected abstract void after(Statement statement, String sql);

    public String toStr(Statement statement, Assist assist, List<Invoker> invokerList) throws AntlrException {
        if (statement == null) {
            return "";
        }
        Statement actualStatement = statement.getActualStatement();
        if (actualStatement != null) {
            return toStr(actualStatement, assist, invokerList);
        }
        String sql = before(statement);
        if (sql != null) {
            return sql;
        }
        Queue<Handler> handlerQueue = null;
        if (invokerList != null && !invokerList.isEmpty()) {
            handlerQueue = new ArrayDeque<>();
            ArrayList<Invoker> invokerArrayList = new ArrayList<>(invokerList);
            for (int i = invokerArrayList.size() - 1; i >= 0; i--) {
                Invoker invoker = invokerArrayList.get(i);
                if (invoker.isAccessible()) {
                    Handler[] handlerList = invoker.handlers();
                    if (handlerList != null && handlerList.length > 0) {
                        for (Handler handler : handlerList) {
                            statement = handler.handlerBefore(statement, assist, this, handlerQueue, invokerList);
                        }
                        if (statement == null) {
                            return "";
                        }
                    }
                }
            }
        }
        switch (statement.getNameId()) {
            case -1044920343://PackageStatement
                sql = toString((PackageStatement) statement, assist, invokerList);
                break;
            case 1282053276://BraceStatement
                sql = toString((BraceStatement) statement, assist, invokerList);
                break;
            case -749918540://ConditionStatement
                sql = toString((ConditionStatement) statement, assist, invokerList);
                break;
            case 1104960935://QueryStatement
                sql = toString((QueryStatement) statement, assist, invokerList);
                break;
            case -719831402://InsertStatement
                sql = toString((InsertStatement) statement, assist, invokerList);
                break;
            case 1587022413://ValuesStatement
                sql = toString((InsertStatement.ValuesStatement) statement, assist, invokerList);
                break;
            case 588215954://DuplicateKeyUpdateStatement
                sql = toString((InsertStatement.DuplicateKeyUpdateStatement) statement, assist, invokerList);
                break;
            case 416565062://ValuesReferenceStatement
                sql = toString((InsertStatement.ValuesReferenceStatement) statement, assist, invokerList);
                break;
            case -1393996455://RowAliasStatement
                sql = toString((InsertStatement.RowAliasStatement) statement, assist, invokerList);
                break;
            case -1876649338://UpdateStatement
                sql = toString((UpdateStatement) statement, assist, invokerList);
                break;
            case 1995025380://DeleteStatement
                sql = toString((DeleteStatement) statement, assist, invokerList);
                break;
            case 1652540603://ReplaceIntoStatement
                sql = toString((ReplaceIntoStatement) statement, assist, invokerList);
                break;
            case 1328458111://LoadDataStatement
                sql = toString((LoadDataStatement) statement, assist, invokerList);
                break;
            case -419150039://WithStatement
                sql = toString((WithStatement) statement, assist, invokerList);
                break;
            case -574737531://WithAliasStatement
                sql = toString((WithStatement.WithAliasStatement) statement, assist, invokerList);
                break;
            case 669165491://SelectStatement
                sql = toString((SelectStatement) statement, assist, invokerList);
                break;
            case 267949595://ListColumnStatement
                sql = toString((ListColumnStatement) statement, assist, invokerList);
                break;
            case 1128438047://AliasStatement
                sql = toString((AliasStatement) statement, assist, invokerList);
                break;
            case -1787194369://CaseStatement
                sql = toString((CaseStatement) statement, assist, invokerList);
                break;
            case -1577722216://WhenThenStatement
                sql = toString((CaseStatement.WhenThenStatement) statement, assist, invokerList);
                break;
            case 1521151080://WhereStatement
                sql = toString((WhereStatement) statement, assist, invokerList);
                break;
            case -479460728://HintStatement
                sql = toString((HintStatement) statement, assist, invokerList);
                break;
            case 414383568://GroupStatement
                sql = toString((GroupStatement) statement, assist, invokerList);
                break;
            case 838579882://HavingStatement
                sql = toString((HavingStatement) statement, assist, invokerList);
                break;
            case -1011838145://WindowStatement
                sql = toString((WindowStatement) statement, assist, invokerList);
                break;
            case -424970490://NamedWindowStatement
                sql = toString((NamedWindowStatement) statement, assist, invokerList);
                break;
            case 1833362913://OrderStatement
                sql = toString((OrderStatement) statement, assist, invokerList);
                break;
            case 1248285214://AscStatement
                sql = toString((OrderStatement.AscStatement) statement, assist, invokerList);
                break;
            case -1171239490://DescStatement
                sql = toString((OrderStatement.DescStatement) statement, assist, invokerList);
                break;
            case -428422124://LimitStatement
                sql = toString((LimitStatement) statement, assist, invokerList);
                break;
            case 615446400://UnionStatement
                sql = toString((UnionStatement) statement, assist, invokerList);
                break;
            case -1130070339://ForUpdateStatement
                sql = toString((ForUpdateStatement) statement, assist, invokerList);
                break;
            case -444173817://ForUpdateNoWaitStatement
                sql = toString((ForUpdateNoWaitStatement) statement, assist, invokerList);
                break;
            case 1602604526://ADDStatement
                sql = toString((OperStatement.ADDStatement) statement, assist, invokerList);
                break;
            case -236816094://LLMStatement
                sql = toString((OperStatement.LLMStatement) statement, assist, invokerList);
                break;
            case -1654093342://RRMStatement
                sql = toString((OperStatement.RRMStatement) statement, assist, invokerList);
                break;
            case -459248849://SUBStatement
                sql = toString((OperStatement.SUBStatement) statement, assist, invokerList);
                break;
            case -477739203://STARStatement
                sql = toString((OperStatement.STARStatement) statement, assist, invokerList);
                break;
            case -135835402://DIVIDEStatement
                sql = toString((OperStatement.DIVIDEStatement) statement, assist, invokerList);
                break;
            case -1942212610://DIVStatement
                sql = toString((OperStatement.DIVStatement) statement, assist, invokerList);
                break;
            case 565001389://MODStatement
                sql = toString((OperStatement.MODStatement) statement, assist, invokerList);
                break;
            case 1698782162://JsonExtractOperatorStatement
                sql = toString((OperStatement.JsonExtractOperatorStatement) statement, assist, invokerList);
                break;
            case -1606290160://JsonUnquoteOperatorStatement
                sql = toString((OperStatement.JsonUnquoteOperatorStatement) statement, assist, invokerList);
                break;
            case 1462204615://LTStatement
                sql = toString((OperStatement.LTStatement) statement, assist, invokerList);
                break;
            case -1329112489://LEQStatement
                sql = toString((OperStatement.LEQStatement) statement, assist, invokerList);
                break;
            case 1857026818://GTStatement
                sql = toString((OperStatement.GTStatement) statement, assist, invokerList);
                break;
            case -1974526084://GEQStatement
                sql = toString((OperStatement.GEQStatement) statement, assist, invokerList);
                break;
            case 1745502755://EQStatement
                sql = toString((OperStatement.EQStatement) statement, assist, invokerList);
                break;
            case 1803122607://NullSafeEqStatement
                sql = toString((OperStatement.NullSafeEqStatement) statement, assist, invokerList);
                break;
            case -1070947051://NEQStatement
                sql = toString((OperStatement.NEQStatement) statement, assist, invokerList);
                break;
            case 1921203096://LIKEStatement
                sql = toString((OperStatement.LIKEStatement) statement, assist, invokerList);
                break;
            case -761134956://SoundsLikeStatement
                sql = toString((OperStatement.SoundsLikeStatement) statement, assist, invokerList);
                break;
            case -993757634://MemberOfStatement
                sql = toString((OperStatement.MemberOfStatement) statement, assist, invokerList);
                break;
            case -1797237146://RegExpStatement
                sql = toString((OperStatement.RegExpStatement) statement, assist, invokerList);
                break;
            case -1540362395://ISStatement
                sql = toString((OperStatement.ISStatement) statement, assist, invokerList);
                break;
            case -557794870://INStatement
                sql = toString((OperStatement.INStatement) statement, assist, invokerList);
                break;
            case 1844835324://NOTStatement
                sql = toString((OperStatement.NOTStatement) statement, assist, invokerList);
                break;
            case 1750730867://EXISTSStatement
                sql = toString((OperStatement.EXISTSStatement) statement, assist, invokerList);
                break;
            case -49195369://SymbolStatement
                sql = toString((SymbolStatement) statement, assist, invokerList);
                break;
            case -186849714://BinaryStatement
                sql = toString((BinaryStatement) statement, assist, invokerList);
                break;
            case -1506049015://CollateStatement
                sql = toString((CollateStatement) statement, assist, invokerList);
                break;
            case 644202912://LiteralStatement
                sql = toString((LiteralStatement) statement, assist, invokerList);
                break;
            case -1594632792://UserVariableStatement
                sql = toString((UserVariableStatement) statement, assist, invokerList);
                break;
            case 179292979://SelectIntoStatement
                sql = toString((SelectIntoStatement) statement, assist, invokerList);
                break;
            case -918666854://SingleMarkStatement
                sql = toString((SymbolStatement.SingleMarkStatement) statement, assist, invokerList);
                break;
            case -1225453250://AsciiStatement
                sql = toString((FunctionStatement.AsciiStatement) statement, assist, invokerList);
                break;
            case -1053292845://CharLengthStatement
                sql = toString((FunctionStatement.CharLengthStatement) statement, assist, invokerList);
                break;
            case 252356873://LengthStatement
                sql = toString((FunctionStatement.LengthStatement) statement, assist, invokerList);
                break;
            case 11485339://ConcatStatement
                sql = toString((FunctionStatement.ConcatStatement) statement, assist, invokerList);
                break;
            case -1658466212://GroupConcatStatement
                sql = toString((FunctionStatement.GroupConcatStatement) statement, assist, invokerList);
                break;
            case 231026207://ConcatWsStatement
                sql = toString((FunctionStatement.ConcatWsStatement) statement, assist, invokerList);
                break;
            case -346453158://StrcmpStatement
                sql = toString((FunctionStatement.StrcmpStatement) statement, assist, invokerList);
                break;
            case -1446923477://FindInSetStatement
                sql = toString((FunctionStatement.FindInSetStatement) statement, assist, invokerList);
                break;
            case -1633513437://InStrStatement
                sql = toString((FunctionStatement.InStrStatement) statement, assist, invokerList);
                break;
            case -1760752099://LocateStatement
                sql = toString((FunctionStatement.LocateStatement) statement, assist, invokerList);
                break;
            case 1941061459://LcaseStatement
                sql = toString((FunctionStatement.LcaseStatement) statement, assist, invokerList);
                break;
            case -1907115122://LowerStatement
                sql = toString((FunctionStatement.LowerStatement) statement, assist, invokerList);
                break;
            case -678694648://LeftStatement
                sql = toString((FunctionStatement.LeftStatement) statement, assist, invokerList);
                break;
            case 1855648467://RightStatement
                sql = toString((FunctionStatement.RightStatement) statement, assist, invokerList);
                break;
            case -1634847071://LtrimStatement
                sql = toString((FunctionStatement.LtrimStatement) statement, assist, invokerList);
                break;
            case -1775150899://ReverseStatement
                sql = toString((FunctionStatement.ReverseStatement) statement, assist, invokerList);
                break;
            case -8608453://ReplaceStatement
                sql = toString((FunctionStatement.ReplaceStatement) statement, assist, invokerList);
                break;
            case -373231525://RtrimStatement
                sql = toString((FunctionStatement.RtrimStatement) statement, assist, invokerList);
                break;
            case 1690328190://SubStrStatement
                sql = toString((FunctionStatement.SubStrStatement) statement, assist, invokerList);
                break;
            case -1068135603://TrimStatement
                sql = toString((FunctionStatement.TrimStatement) statement, assist, invokerList);
                break;
            case 1864297257://SpaceStatement
                sql = toString((FunctionStatement.SpaceStatement) statement, assist, invokerList);
                break;
            case 1686001130://UcaseStatement
                sql = toString((FunctionStatement.UcaseStatement) statement, assist, invokerList);
                break;
            case 935809805://UpperStatement
                sql = toString((FunctionStatement.UpperStatement) statement, assist, invokerList);
                break;
            case -14713752://LpadStatement
                sql = toString((FunctionStatement.LpadStatement) statement, assist, invokerList);
                break;
            case 1581904372://RepeatStatement
                sql = toString((FunctionStatement.RepeatStatement) statement, assist, invokerList);
                break;
            case -1775131794://RpadStatement
                sql = toString((FunctionStatement.RpadStatement) statement, assist, invokerList);
                break;
            case -1412528835://AbsStatement
                sql = toString((FunctionStatement.AbsStatement) statement, assist, invokerList);
                break;
            case -633655587://AvgStatement
                sql = toString((FunctionStatement.AvgStatement) statement, assist, invokerList);
                break;
            case -800573847://AcosStatement
                sql = toString((FunctionStatement.AcosStatement) statement, assist, invokerList);
                break;
            case 144123448://AsinStatement
                sql = toString((FunctionStatement.AsinStatement) statement, assist, invokerList);
                break;
            case -2095197289://SinStatement
                sql = toString((FunctionStatement.SinStatement) statement, assist, invokerList);
                break;
            case 1763915151://AtanStatement
                sql = toString((FunctionStatement.AtanStatement) statement, assist, invokerList);
                break;
            case 46464285://Atan2Statement
                sql = toString((FunctionStatement.Atan2Statement) statement, assist, invokerList);
                break;
            case -1856813622://CeilStatement
                sql = toString((FunctionStatement.CeilStatement) statement, assist, invokerList);
                break;
            case 651418962://CeilingStatement
                sql = toString((FunctionStatement.CeilingStatement) statement, assist, invokerList);
                break;
            case 1255072712://CosStatement
                sql = toString((FunctionStatement.CosStatement) statement, assist, invokerList);
                break;
            case 1058559207://CotStatement
                sql = toString((FunctionStatement.CotStatement) statement, assist, invokerList);
                break;
            case -1295940288://CountStatement
                sql = toString((FunctionStatement.CountStatement) statement, assist, invokerList);
                break;
            case -1184881678://ExpStatement
                sql = toString((FunctionStatement.ExpStatement) statement, assist, invokerList);
                break;
            case 184139491://FloorStatement
                sql = toString((FunctionStatement.FloorStatement) statement, assist, invokerList);
                break;
            case 647820781://LnStatement
                sql = toString((FunctionStatement.LnStatement) statement, assist, invokerList);
                break;
            case 480011947://LogStatement
                sql = toString((FunctionStatement.LogStatement) statement, assist, invokerList);
                break;
            case -1099829375://Log2Statement
                sql = toString((FunctionStatement.Log2Statement) statement, assist, invokerList);
                break;
            case -640291732://Log10Statement
                sql = toString((FunctionStatement.Log10Statement) statement, assist, invokerList);
                break;
            case 950847627://MaxStatement
                sql = toString((FunctionStatement.MaxStatement) statement, assist, invokerList);
                break;
            case 1425273693://MinStatement
                sql = toString((FunctionStatement.MinStatement) statement, assist, invokerList);
                break;
            case 1198635181://ModStatement
                sql = toString((FunctionStatement.ModStatement) statement, assist, invokerList);
                break;
            case -1262449834://PiStatement
                sql = toString((FunctionStatement.PiStatement) statement, assist, invokerList);
                break;
            case 2147094039://2147094039
                sql = toString((FunctionStatement.PowStatement) statement, assist, invokerList);
                break;
            case 365617674://PowerStatement
                sql = toString((FunctionStatement.PowerStatement) statement, assist, invokerList);
                break;
            case -1301936470://RandStatement
                sql = toString((FunctionStatement.RandStatement) statement, assist, invokerList);
                break;
            case -1440136287://RoundStatement
                sql = toString((FunctionStatement.RoundStatement) statement, assist, invokerList);
                break;
            case 1460912146://SignStatement
                sql = toString((FunctionStatement.SignStatement) statement, assist, invokerList);
                break;
            case -1272102897://SqrtStatement
                sql = toString((FunctionStatement.SqrtStatement) statement, assist, invokerList);
                break;
            case -1987263612://SumStatement
                sql = toString((FunctionStatement.SumStatement) statement, assist, invokerList);
                break;
            case -475405586://TanStatement
                sql = toString((FunctionStatement.TanStatement) statement, assist, invokerList);
                break;
            case 67432073://TruncateStatement
                sql = toString((FunctionStatement.TruncateStatement) statement, assist, invokerList);
                break;
            case -295868228://DateAddStatement
                sql = toString((FunctionStatement.DateAddStatement) statement, assist, invokerList);
                break;
            case 1937245693://DateSubStatement
                sql = toString((FunctionStatement.DateSubStatement) statement, assist, invokerList);
                break;
            case -937838815://CurDateStatement
                sql = toString((FunctionStatement.CurDateStatement) statement, assist, invokerList);
                break;
            case 520761480://CurrentDateStatement
                sql = toString((FunctionStatement.CurrentDateStatement) statement, assist, invokerList);
                break;
            case -610900254://CurTimeStatement
                sql = toString((FunctionStatement.CurTimeStatement) statement, assist, invokerList);
                break;
            case 847700041://CurrentTimeStatement
                sql = toString((FunctionStatement.CurrentTimeStatement) statement, assist, invokerList);
                break;
            case -544809540://DateDiffStatement
                sql = toString((FunctionStatement.DateDiffStatement) statement, assist, invokerList);
                break;
            case -407410349://DayStatement
                sql = toString((FunctionStatement.DayStatement) statement, assist, invokerList);
                break;
            case 1061440597://StrToDateStatement
                sql = toString((FunctionStatement.StrToDateStatement) statement, assist, invokerList);
                break;
            case -954783318://DateForMatStatement
                sql = toString((FunctionStatement.DateForMatStatement) statement, assist, invokerList);
                break;
            case -1214524309://YearExtractStatement
                sql = toString((FunctionStatement.ExtractStatement.YearExtractStatement) statement, assist, invokerList);
                break;
            case 812766362://QuarterExtractStatement
                sql = toString((FunctionStatement.ExtractStatement.QuarterExtractStatement) statement, assist, invokerList);
                break;
            case 347382894://MonthExtractStatement
                sql = toString((FunctionStatement.ExtractStatement.MonthExtractStatement) statement, assist, invokerList);
                break;
            case -973431262://WeekExtractStatement
                sql = toString((FunctionStatement.ExtractStatement.WeekExtractStatement) statement, assist, invokerList);
                break;
            case -502872694://DayExtractStatement
                sql = toString((FunctionStatement.ExtractStatement.DayExtractStatement) statement, assist, invokerList);
                break;
            case -1175841774://HourExtractStatement
                sql = toString((FunctionStatement.ExtractStatement.HourExtractStatement) statement, assist, invokerList);
                break;
            case -1313743806://MinuteExtractStatement
                sql = toString((FunctionStatement.ExtractStatement.MinuteExtractStatement) statement, assist, invokerList);
                break;
            case -194463070://SecondExtractStatement
                sql = toString((FunctionStatement.ExtractStatement.SecondExtractStatement) statement, assist, invokerList);
                break;
            case 1095504383://DayOfYearStatement
                sql = toString((FunctionStatement.DayOfYearStatement) statement, assist, invokerList);
                break;
            case 994304971://HourStatement
                sql = toString((FunctionStatement.HourStatement) statement, assist, invokerList);
                break;
            case 1965625097://LastDayStatement
                sql = toString((FunctionStatement.LastDayStatement) statement, assist, invokerList);
                break;
            case 2134372763://MinuteStatement
                sql = toString((FunctionStatement.MinuteStatement) statement, assist, invokerList);
                break;
            case 1501217519://MonthStatement
                sql = toString((FunctionStatement.MonthStatement) statement, assist, invokerList);
                break;
            case 181908705://UnixTimeStampStatement
                sql = toString((FunctionStatement.UnixTimeStampStatement) statement, assist, invokerList);
                break;
            case 323576272://FromUnixTimeStatement
                sql = toString((FunctionStatement.FromUnixTimeStatement) statement, assist, invokerList);
                break;
            case 417418561://DateStatement
                sql = toString((FunctionStatement.DateStatement) statement, assist, invokerList);
                break;
            case -1921482439://TimeStampStatement
                sql = toString((FunctionStatement.TimeStampStatement) statement, assist, invokerList);
                break;
            case 1888928601://NowStatement
                sql = toString((FunctionStatement.NowStatement) statement, assist, invokerList);
                break;
            case 713230260://SysDateStatement
                sql = toString((FunctionStatement.SysDateStatement) statement, assist, invokerList);
                break;
            case 979905603://QuarterStatement
                sql = toString((FunctionStatement.QuarterStatement) statement, assist, invokerList);
                break;
            case 863272763://SecondStatement
                sql = toString((FunctionStatement.SecondStatement) statement, assist, invokerList);
                break;
            case 165066792://DayOfWeekStatement
                sql = toString((FunctionStatement.DayOfWeekStatement) statement, assist, invokerList);
                break;
            case -786497689://WeekDayStatement
                sql = toString((FunctionStatement.WeekDayStatement) statement, assist, invokerList);
                break;
            case 1773061735://WeekOfYearStatement
                sql = toString((FunctionStatement.WeekOfYearStatement) statement, assist, invokerList);
                break;
            case 589882770://YearStatement
                sql = toString((FunctionStatement.YearStatement) statement, assist, invokerList);
                break;
            case 849271629://YearIntervalStatement
                sql = toString((IntervalStatement.YearIntervalStatement) statement, assist, invokerList);
                break;
            case -729227010://QuarterIntervalStatement
                sql = toString((IntervalStatement.QuarterIntervalStatement) statement, assist, invokerList);
                break;
            case 2023754666://MonthIntervalStatement
                sql = toString((IntervalStatement.MonthIntervalStatement) statement, assist, invokerList);
                break;
            case -266778506://WeekIntervalStatement
                sql = toString((IntervalStatement.WeekIntervalStatement) statement, assist, invokerList);
                break;
            case 1435635214://DayIntervalStatement
                sql = toString((IntervalStatement.DayIntervalStatement) statement, assist, invokerList);
                break;
            case 2048430214://HourIntervalStatement
                sql = toString((IntervalStatement.HourIntervalStatement) statement, assist, invokerList);
                break;
            case 2068434518://MinuteIntervalStatement
                sql = toString((IntervalStatement.MinuteIntervalStatement) statement, assist, invokerList);
                break;
            case -1888568330://SecondIntervalStatement
                sql = toString((IntervalStatement.SecondIntervalStatement) statement, assist, invokerList);
                break;
            case 638268872://MysqlIntervalStatement
                sql = toString((IntervalStatement.MysqlIntervalStatement) statement, assist, invokerList);
                break;
            case 552589950://IsNullStatement
                sql = toString((FunctionStatement.IsNullStatement) statement, assist, invokerList);
                break;
            case -1465082517://IfNullStatement
                sql = toString((FunctionStatement.IfNullStatement) statement, assist, invokerList);
                break;
            case -1082423960://CoalesceStatement
                sql = toString((FunctionStatement.CoalesceStatement) statement, assist, invokerList);
                break;
            case 1058233515://NullIfStatement
                sql = toString((FunctionStatement.NullIfStatement) statement, assist, invokerList);
                break;
            case -979151694://IfStatement
                sql = toString((FunctionStatement.IfStatement) statement, assist, invokerList);
                break;
            case -439929648://CastStatement
                sql = toString((FunctionStatement.CastStatement) statement, assist, invokerList);
                break;
            case 1125382932://SignedCastStatement
                sql = toString((CastTypeStatement.SignedCastStatement) statement, assist, invokerList);
                break;
            case -110650437://UnSignedCastStatement
                sql = toString((CastTypeStatement.UnSignedCastStatement) statement, assist, invokerList);
                break;
            case -533298156://FloatCastStatement
                sql = toString((CastTypeStatement.FloatCastStatement) statement, assist, invokerList);
                break;
            case -19596161://DoubleCastStatement
                sql = toString((CastTypeStatement.DoubleCastStatement) statement, assist, invokerList);
                break;
            case 1181056282://CharCastStatement
                sql = toString((CastTypeStatement.CharCastStatement) statement, assist, invokerList);
                break;
            case -1625821246://DateCastStatement
                sql = toString((CastTypeStatement.DateCastStatement) statement, assist, invokerList);
                break;
            case 1095030531://TimeCastStatement
                sql = toString((CastTypeStatement.TimeCastStatement) statement, assist, invokerList);
                break;
            case 486197493://DateTimeCastStatement
                sql = toString((CastTypeStatement.DateTimeCastStatement) statement, assist, invokerList);
                break;
            case 199426367://DecimalCastStatement
                sql = toString((CastTypeStatement.DecimalCastStatement) statement, assist, invokerList);
                break;
            case -1898463032://JsonCastStatement
                sql = toString((CastTypeStatement.JsonCastStatement) statement, assist, invokerList);
                break;
            case 6301980://ConvertStatement
                sql = toString((FunctionStatement.ConvertStatement) statement, assist, invokerList);
                break;
            case 1773440088://SignedConvertStatement
                sql = toString((ConvertTypeStatement.SignedConvertStatement) statement, assist, invokerList);
                break;
            case -142027183://UnSignedConvertStatement
                sql = toString((ConvertTypeStatement.UnSignedConvertStatement) statement, assist, invokerList);
                break;
            case 1603887960://FloatConvertStatement
                sql = toString((ConvertTypeStatement.FloatConvertStatement) statement, assist, invokerList);
                break;
            case -1963421939://
                sql = toString((ConvertTypeStatement.DoubleConvertStatement) statement, assist, invokerList);
                break;
            case -1814133614://CharConvertStatement
                sql = toString((ConvertTypeStatement.CharConvertStatement) statement, assist, invokerList);
                break;
            case 1510682858://DateConvertStatement
                sql = toString((ConvertTypeStatement.DateConvertStatement) statement, assist, invokerList);
                break;
            case -511805943://TimeConvertStatement
                sql = toString((ConvertTypeStatement.TimeConvertStatement) statement, assist, invokerList);
                break;
            case -609949993://DateTimeConvertStatement
                sql = toString((ConvertTypeStatement.DateTimeConvertStatement) statement, assist, invokerList);
                break;
            case -1118612915://DecimalConvertStatement
                sql = toString((ConvertTypeStatement.DecimalConvertStatement) statement, assist, invokerList);
                break;
            case -2100916864://UsingConvertStatement
                sql = toString((ConvertTypeStatement.UsingConvertStatement) statement, assist, invokerList);
                break;
            case 689682023://BETWEENStatement
                sql = toString((OperStatement.BETWEENStatement) statement, assist, invokerList);
                break;
            case -1712517890://QuantifiedComparisonStatement
                sql = toString((OperStatement.QuantifiedComparisonStatement) statement, assist, invokerList);
                break;
            case 812960120://ANDStatement
                sql = toString((OperStatement.ANDStatement) statement, assist, invokerList);
                break;
            case 105041637://BITANDStatement
                sql = toString((OperStatement.BITANDStatement) statement, assist, invokerList);
                break;
            case -233322561://BITORStatement
                sql = toString((OperStatement.BITORStatement) statement, assist, invokerList);
                break;
            case -1474196255://BITXORStatement
                sql = toString((OperStatement.BITXORStatement) statement, assist, invokerList);
                break;
            case 759344844://ORStatement
                sql = toString((OperStatement.ORStatement) statement, assist, invokerList);
                break;
            case -766277772://XORStatement
                sql = toString((OperStatement.XORStatement) statement, assist, invokerList);
                break;
            case 847732933://FromStatement
                sql = toString((FromStatement) statement, assist, invokerList);
                break;
            case 1468690328://LateralStatement
                sql = toString((LateralStatement) statement, assist, invokerList);
                break;
            case -1989634573://TablePartitionStatement
                sql = toString((TablePartitionStatement) statement, assist, invokerList);
                break;
            case -2143064285://ValuesTableStatement
                sql = toString((ValuesTableStatement) statement, assist, invokerList);
                break;
            case -1528164585://ValuesRowStatement
                sql = toString((ValuesRowStatement) statement, assist, invokerList);
                break;
            case 1666313854://LeftJoinStatement
                sql = toString((JoinStatement.LeftJoinStatement) statement, assist, invokerList);
                break;
            case -198896951://RightJoinStatement
                sql = toString((JoinStatement.RightJoinStatement) statement, assist, invokerList);
                break;
            case -133909297://InnerJoinStatement
                sql = toString((JoinStatement.InnerJoinStatement) statement, assist, invokerList);
                break;
            case 1286625061://CrossJoinStatement
                sql = toString((JoinStatement.CrossJoinStatement) statement, assist, invokerList);
                break;
            case -1532311306://FullJoinStatement
                sql = toString((JoinStatement.FullJoinStatement) statement, assist, invokerList);
                break;
            case -1697491280://CommaJoinStatement
                sql = toString((JoinStatement.CommaJoinStatement) statement, assist, invokerList);
                break;
            case 1749719820://RowNumberStatement
                sql = toString((FunctionStatement.RowNumberStatement) statement, assist, invokerList);
                break;
            case -1469486373://OverStatement
                sql = toString((OverStatement) statement, assist, invokerList);
                break;
            case -1989568059://PartitionStatement
                sql = toString((WindowSpecificationStatement.PartitionStatement) statement, assist, invokerList);
                break;
            case -274627620://WindowSpecificationStatement
                sql = toString((WindowSpecificationStatement) statement, assist, invokerList);
                break;
            case 1140466354://WindowFrameStatement
                sql = toString((WindowFrameStatement) statement, assist, invokerList);
                break;
            case 729159105://WindowBoundStatement
                sql = toString((WindowBoundStatement) statement, assist, invokerList);
                break;
            case 792918965://InvokerStatement
                sql = toString((InvokerStatement) statement, assist, invokerList);
                break;
            case -1013766537://FuncOverStatement
                sql = toString((FuncOverStatement) statement, assist, invokerList);
                break;
            case -1652936693://MyFunctionStatement
                sql = toString((MyFunctionStatement) statement, assist, invokerList);
                break;
            case 1051378435://DdlStatement
                sql = toString((DdlStatement) statement, assist, invokerList);
                break;
            case 639930334://ToCharStatement
                sql = toString((FunctionStatement.ToCharStatement) statement, assist, invokerList);
                break;
            case -485043189://ToNumberStatement
                sql = toString((FunctionStatement.ToNumberStatement) statement, assist, invokerList);
                break;
            case -2079680890://ToDateStatement
                sql = toString((FunctionStatement.ToDateStatement) statement, assist, invokerList);
                break;
            case -1150076140://ToTimeStampStatement
                sql = toString((FunctionStatement.ToTimeStampStatement) statement, assist, invokerList);
                break;
            case -507215082://JsonExtractStatement
                sql = toString((FunctionStatement.JsonExtractStatement) statement, assist, invokerList);
                break;
            case -1663485356://JsonUnquoteStatement
                sql = toString((FunctionStatement.JsonUnquoteStatement) statement, assist, invokerList);
                break;
            case -453836088://JsonObjectStatement
                sql = toString((FunctionStatement.JsonObjectStatement) statement, assist, invokerList);
                break;
            case 1380788798://JsonArrayStatement
                sql = toString((FunctionStatement.JsonArrayStatement) statement, assist, invokerList);
                break;
            case -1190036929://JsonArrayAggStatement
                sql = toString((FunctionStatement.JsonArrayAggStatement) statement, assist, invokerList);
                break;
            case -1723176630://MatchStatement
                sql = toString((MatchStatement) statement, assist, invokerList);
                break;
            case 336344169://JsonTableStatement
                sql = toString((JsonTableStatement) statement, assist, invokerList);
                break;
            case 1623361062://JsonValueStatement
                sql = toString((JsonValueStatement) statement, assist, invokerList);
                break;
            case -90385098://ReturnParameterStatement
                sql = toString((FunctionStatement.ReturnParameterStatement) statement, assist, invokerList);
                break;
            default:
                if (statement instanceof IStatement) {
                    sql = ((IStatement) statement).toString(this, assist, invokerList);
                } else {
                    throw new AntlrException(statement.getClass().getName() + "未进行翻译，nameId：" + statement.getNameId());
                }
        }
        if (handlerQueue != null && !handlerQueue.isEmpty()) {
            // before 阶段可能重写 AST，after 阶段必须基于最终 SQL 依次执行收尾处理器。
            while (!handlerQueue.isEmpty()) {
                sql = handlerQueue.poll().handlerAfter(statement, assist, sql);
            }
        }
        after(statement, sql);
        return sql;
    }

    protected abstract String toString(PackageStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.RepeatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.InStrStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.LocateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.DateForMatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ExtractStatement.YearExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ExtractStatement.QuarterExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ExtractStatement.MonthExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ExtractStatement.WeekExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ExtractStatement.DayExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ExtractStatement.HourExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ExtractStatement.MinuteExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ExtractStatement.SecondExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.StrToDateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(UnionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(ForUpdateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(ForUpdateNoWaitStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(AliasStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(IntervalStatement.YearIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(IntervalStatement.QuarterIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(IntervalStatement.MonthIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(IntervalStatement.WeekIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(IntervalStatement.DayIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(IntervalStatement.HourIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(IntervalStatement.MinuteIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(IntervalStatement.SecondIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(IntervalStatement.MysqlIntervalStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(UpdateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(InsertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(InsertStatement.ValuesStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(InsertStatement.DuplicateKeyUpdateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(InsertStatement.ValuesReferenceStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(InsertStatement.RowAliasStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(DeleteStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(ReplaceIntoStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(LoadDataStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(LimitStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OrderStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OrderStatement.AscStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OrderStatement.DescStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(HavingStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(WindowStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(NamedWindowStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(GroupStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(WhereStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(HintStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.LTStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.LEQStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.GTStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.GEQStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.EQStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.NullSafeEqStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.NEQStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.LIKEStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.SoundsLikeStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.MemberOfStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.RegExpStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.ISStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.INStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.NOTStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.EXISTSStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.STARStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.DIVIDEStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.DIVStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.MODStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.JsonExtractOperatorStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.JsonUnquoteOperatorStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(BraceStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(ListColumnStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(SymbolStatement statement, Assist assist, List<Invoker> invokerList);

    protected abstract String toString(BinaryStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(CollateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(LiteralStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(UserVariableStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(SelectIntoStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(SymbolStatement.SingleMarkStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(QueryStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(WithStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(WithStatement.WithAliasStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(SelectStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.AsciiStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.CharLengthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.LengthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ConcatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.GroupConcatStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ConcatWsStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.StrcmpStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.FindInSetStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.LcaseStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.LowerStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(ConditionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.LeftStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.RightStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.LtrimStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ReverseStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ReplaceStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.RtrimStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.SubStrStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.TrimStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.SpaceStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.UcaseStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.UpperStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.LpadStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.RpadStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.AbsStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.AvgStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.AcosStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.AsinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.SinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.AtanStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.Atan2Statement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.CeilStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.CeilingStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.CosStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.CotStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.CountStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ExpStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.FloorStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.LnStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.LogStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.Log2Statement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.Log10Statement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.MaxStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.MinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ModStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.PiStatement statement, Assist assist, List<Invoker> invokerList);

    protected abstract String toString(FunctionStatement.PowStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.PowerStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.RandStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.RoundStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.SignStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.SqrtStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.SumStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.TanStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.TruncateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.DateAddStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.DateSubStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.CurDateStatement statement, Assist assist, List<Invoker> invokerList);

    protected abstract String toString(FunctionStatement.CurrentDateStatement statement, Assist assist, List<Invoker> invokerList);

    protected abstract String toString(FunctionStatement.CurTimeStatement statement, Assist assist, List<Invoker> invokerList);

    protected abstract String toString(FunctionStatement.CurrentTimeStatement statement, Assist assist, List<Invoker> invokerList);

    protected abstract String toString(FunctionStatement.DateDiffStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.DayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.DayOfWeekStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.DayOfYearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.HourStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.MinuteStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.LastDayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.MonthStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.UnixTimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.FromUnixTimeStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.DateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.TimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.NowStatement statement, Assist assist, List<Invoker> invokerList);

    protected abstract String toString(FunctionStatement.SysDateStatement statement, Assist assist, List<Invoker> invokerList);

    protected abstract String toString(FunctionStatement.QuarterStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.SecondStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.WeekDayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.WeekOfYearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.YearStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.IsNullStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.IfNullStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.CoalesceStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.NullIfStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.IfStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ToCharStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ToNumberStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ToDateStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ToTimeStampStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.JsonExtractStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.JsonUnquoteStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.JsonObjectStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.JsonArrayStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.JsonArrayAggStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(MatchStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(JsonTableStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(JsonValueStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.CastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(CastTypeStatement.SignedCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(CastTypeStatement.UnSignedCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(CastTypeStatement.FloatCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(CastTypeStatement.DoubleCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(CastTypeStatement.CharCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(CastTypeStatement.DateCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(CastTypeStatement.TimeCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(CastTypeStatement.DateTimeCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(CastTypeStatement.DecimalCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(CastTypeStatement.JsonCastStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(ConvertTypeStatement.SignedConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(ConvertTypeStatement.UnSignedConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(ConvertTypeStatement.FloatConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(ConvertTypeStatement.DoubleConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(ConvertTypeStatement.CharConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(ConvertTypeStatement.DateConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(ConvertTypeStatement.TimeConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(ConvertTypeStatement.DateTimeConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(ConvertTypeStatement.DecimalConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(ConvertTypeStatement.UsingConvertStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.ADDStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.LLMStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.RRMStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.SUBStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(CaseStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(CaseStatement.WhenThenStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.BETWEENStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.QuantifiedComparisonStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.ANDStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.BITANDStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.BITORStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.BITXORStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.ORStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OperStatement.XORStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FromStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(LateralStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(TablePartitionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(ValuesTableStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(ValuesRowStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(JoinStatement.LeftJoinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(JoinStatement.RightJoinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(JoinStatement.InnerJoinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(JoinStatement.CrossJoinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(JoinStatement.FullJoinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(JoinStatement.CommaJoinStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.RowNumberStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(OverStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(WindowSpecificationStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(WindowSpecificationStatement.PartitionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(WindowFrameStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(WindowBoundStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(InvokerStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FuncOverStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(MyFunctionStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(FunctionStatement.ReturnParameterStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;

    protected abstract String toString(DdlStatement statement, Assist assist, List<Invoker> invokerList) throws AntlrException;
}
