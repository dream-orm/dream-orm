package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.DefaultMyFunctionFactory;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.util.ExprUtil;

import java.util.*;

/**
 * 语法表达式解析基类。
 * 根据当前可接受的 ExprType 集合分发表达式节点，并提供子句解析器的统一遍历框架。
 */
public abstract class SqlExpr {
    //单词读取流
    protected ExprReader exprReader;
    protected MyFunctionFactory myFunctionFactory;
    //本语法器是否可解析单词
    protected boolean self;
    //可解析的单词类型
    protected List<ExprType> acceptList = new ArrayList<>();

    public SqlExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        this.exprReader = exprReader;
        if (myFunctionFactory == null) {
            myFunctionFactory = new DefaultMyFunctionFactory();
        }
        this.myFunctionFactory = myFunctionFactory;
    }

    /**
     * 读取下一个词的具体信息
     *
     * @return
     * @throws AntlrException
     */
    public ExprInfo push() throws AntlrException {
        return exprReader.push();
    }

    /**
     * 根据当前词，选择对应的语法解析器
     *
     * @return
     * @throws AntlrException
     */
    public Statement expr() throws AntlrException {
        //获取最后读入的单词信息
        ExprInfo exprInfo = exprReader.getLastInfo();
        if (exprInfo == null) {
            exprInfo = push();
        }
        //获取单词类型
        ExprType exprType = exprInfo.getExprType();
        //判断本语法器是否可解析单词
        if (exprBefore(exprType)) {
            return expr(exprInfo);
        } else {
            return exprNil(exprInfo);
        }
    }

    protected Statement expr(ExprInfo exprInfo) throws AntlrException {
        Statement statement;
        switch (exprInfo.getExprType()) {
            case INT:
                statement = exprInt(exprInfo);
                break;
            case FLOAT:
                statement = exprFloat(exprInfo);
                break;
            case DOUBLE:
                statement = exprDouble(exprInfo);
                break;
            case DOT:
                statement = exprDot(exprInfo);
                break;
            case STR:
                statement = exprStr(exprInfo);
                break;
            case JAVA_STR:
                statement = exprJavaStr(exprInfo);
                break;
            case LETTER:
                statement = exprLetter(exprInfo);
                break;
            case NUMBER:
                statement = exprNumber(exprInfo);
                break;
            case LIKE:
                statement = exprLike(exprInfo);
                break;
            case SOUNDS:
                statement = exprSounds(exprInfo);
                break;
            case MEMBER:
                statement = exprMember(exprInfo);
                break;
            case ESCAPE:
                statement = exprEscape(exprInfo);
                break;
            case REGEXP:
                statement = exprRegExp(exprInfo);
                break;
            case BETWEEN:
                statement = exprBetween(exprInfo);
                break;
            case LBRACE:
                statement = exprLBrace(exprInfo);
                break;
            case RBRACE:
                statement = exprRBrace(exprInfo);
                break;
            case INTERVAL:
                statement = exprInterval(exprInfo);
                break;
            case COMMA:
                statement = exprComma(exprInfo);
                break;
            case SINGLE_MARK:
                statement = exprSingleMark(exprInfo);
                break;
            case MARK:
                statement = exprMark(exprInfo);
                break;
            case ON:
                statement = exprOn(exprInfo);
                break;
            case AS:
                statement = exprAs(exprInfo);
                break;
            case WITH:
                statement = exprWith(exprInfo);
                break;
            case ASC:
                statement = exprAsc(exprInfo);
                break;
            case DESC:
                statement = exprDesc(exprInfo);
                break;
            case ASCII:
                statement = exprAscii(exprInfo);
                break;
            case CHARACTER_LENGTH:
            case CHAR_LENGTH:
                statement = exprCharLength(exprInfo);
                break;
            case LENGTH:
                statement = exprLength(exprInfo);
                break;
            case CONCAT_WS:
                statement = exprConcatWs(exprInfo);
                break;
            case INSTR:
                statement = exprInstr(exprInfo);
                break;
            case LOCATE:
                statement = exprLocate(exprInfo);
                break;
            case LCASE:
                statement = exprLcase(exprInfo);
                break;
            case LOWER:
                statement = exprLower(exprInfo);
                break;
            case LTRIM:
                statement = exprLtrim(exprInfo);
                break;
            case REPEAT:
                statement = exprRepeat(exprInfo);
                break;
            case REVERSE:
                statement = exprReverse(exprInfo);
                break;
            case REPLACE:
                statement = exprReplace(exprInfo);
                break;
            case RTRIM:
                statement = exprRtrim(exprInfo);
                break;
            case STRCMP:
                statement = exprStrcmp(exprInfo);
                break;
            case SEPARATOR:
                statement = exprSeparator(exprInfo);
                break;
            case SUBSTR:
            case SUBSTRING:
                statement = exprSubStr(exprInfo);
                break;
            case SPACE:
                statement = exprSpace(exprInfo);
                break;
            case TRIM:
                statement = exprTrim(exprInfo);
                break;
            case UCASE:
                statement = exprUcase(exprInfo);
                break;
            case UPPER:
                statement = exprUpper(exprInfo);
                break;
            case LPAD:
                statement = exprLpad(exprInfo);
                break;
            case RPAD:
                statement = exprRpad(exprInfo);
                break;
            case ABS:
                statement = exprAbs(exprInfo);
                break;
            case AVG:
                statement = exprAvg(exprInfo);
                break;
            case ACOS:
                statement = exprAcos(exprInfo);
                break;
            case ASIN:
                statement = exprAsin(exprInfo);
                break;
            case SIN:
                statement = exprSin(exprInfo);
                break;
            case ATAN:
                statement = exprAtan(exprInfo);
                break;
            case TRUNCATE:
                statement = exprTruncate(exprInfo);
                break;
            case ALL:
                statement = exprAll(exprInfo);
                break;
            case CEIL:
                statement = exprCeil(exprInfo);
                break;
            case CEILING:
                statement = exprCeiling(exprInfo);
                break;
            case COS:
                statement = exprCos(exprInfo);
                break;
            case COT:
                statement = exprCot(exprInfo);
                break;
            case COUNT:
                statement = exprCount(exprInfo);
                break;
            case EXP:
                statement = exprExp(exprInfo);
                break;
            case FLOOR:
                statement = exprFloor(exprInfo);
                break;
            case LN:
                statement = exprLn(exprInfo);
                break;
            case LOG:
                statement = exprLog(exprInfo);
                break;
            case LOG10:
                statement = exprLog10(exprInfo);
                break;
            case LOG2:
                statement = exprLog2(exprInfo);
                break;
            case MAX:
                statement = exprMax(exprInfo);
                break;
            case MIN:
                statement = exprMin(exprInfo);
                break;
            case PI:
                statement = exprPi(exprInfo);
                break;
            case POW:
                statement = exprPow(exprInfo);
                break;
            case POWER:
                statement = exprPower(exprInfo);
                break;
            case RAND:
                statement = exprRand(exprInfo);
                break;
            case ROUND:
                statement = exprRound(exprInfo);
                break;
            case SIGN:
                statement = exprSign(exprInfo);
                break;
            case SQRT:
                statement = exprSqrt(exprInfo);
                break;
            case SUM:
                statement = exprSum(exprInfo);
                break;
            case TAN:
                statement = exprTan(exprInfo);
                break;
            case ORDER:
                statement = exprOrder(exprInfo);
                break;
            case CURDATE:
                statement = exprCurDate(exprInfo);
                break;
            case CURRENT_DATE:
                statement = exprCurrentDate(exprInfo);
                break;
            case CURTIME:
                statement = exprCurTime(exprInfo);
                break;
            case CURRENT_TIME:
                statement = exprCurrentTime(exprInfo);
                break;
            case DATEDIFF:
                statement = exprDateDiff(exprInfo);
                break;
            case DATE_ADD:
                statement = exprDateAdd(exprInfo);
                break;
            case DATE_SUB:
                statement = exprDateSub(exprInfo);
                break;
            case DATE_FORMAT:
                statement = exprDateFormat(exprInfo);
                break;
            case EXTRACT:
                statement = exprExtract(exprInfo);
                break;
            case DAY:
            case DAYOFMONTH:
                statement = exprDay(exprInfo);
                break;
            case DAYOFWEEK:
                statement = exprDayOfWeek(exprInfo);
                break;
            case DAYOFYEAR:
                statement = exprDayOfYear(exprInfo);
                break;
            case HOUR:
                statement = exprHour(exprInfo);
                break;
            case LAST_DAY:
                statement = exprLastDay(exprInfo);
                break;
            case MINUTE:
                statement = exprMinute(exprInfo);
                break;
            case MONTH:
                statement = exprMonth(exprInfo);
                break;
            case NOW:
                statement = exprNow(exprInfo);
                break;
            case SYSDATE:
                statement = exprSysDate(exprInfo);
                break;
            case QUARTER:
                statement = exprQuarter(exprInfo);
                break;
            case SECOND:
                statement = exprSecond(exprInfo);
                break;
            case TIME:
                statement = exprTime(exprInfo);
                break;
            case WEEK:
                statement = exprWeek(exprInfo);
                break;
            case WEEKDAY:
                statement = exprWeekDay(exprInfo);
                break;
            case WEEKOFYEAR:
                statement = exprWeekOfYear(exprInfo);
                break;
            case YEAR:
                statement = exprYear(exprInfo);
                break;
            case STR_TO_DATE:
                statement = exprStrToDate(exprInfo);
                break;
            case MY_FUNCTION:
                statement = exprMyFunction(exprInfo);
                break;
            case CONVERT:
                statement = exprConvert(exprInfo);
                break;
            case CAST:
                statement = exprCast(exprInfo);
                break;
            case CHAR:
                statement = exprChar(exprInfo);
                break;
            case UNIX_TIMESTAMP:
                statement = exprUnixTimeStamp(exprInfo);
                break;
            case FROM_UNIXTIME:
                statement = exprFromUnixTime(exprInfo);
                break;
            case DATE:
                statement = exprDate(exprInfo);
                break;
            case TIMESTAMP:
                statement = exprTimeStamp(exprInfo);
                break;
            case DATETIME:
                statement = exprDateTime(exprInfo);
                break;
            case SIGNED:
                statement = exprSigned(exprInfo);
                break;
            case UNSIGNED:
                statement = exprUnSigned(exprInfo);
                break;
            case INTEGER:
                statement = exprInteger(exprInfo);
                break;
            case DECIMAL:
                statement = exprDecimal(exprInfo);
                break;
            case COALESCE:
                statement = exprCoalesce(exprInfo);
                break;
            case CONCAT:
                statement = exprConcat(exprInfo);
                break;
            case GROUP_CONCAT:
                statement = exprGroupConcat(exprInfo);
                break;
            case FIND_IN_SET:
                statement = exprFindInSet(exprInfo);
                break;
            case IFNULL:
                statement = exprIfNull(exprInfo);
                break;
            case IF:
                statement = exprIf(exprInfo);
                break;
            case NULLIF:
                statement = exprNullIf(exprInfo);
                break;
            case OFFSET:
                statement = exprOffSet(exprInfo);
                break;
            case UNION:
                statement = exprUnion(exprInfo);
                break;
            case INTERSECT:
                statement = exprIntersect(exprInfo);
                break;
            case EXCEPT:
                statement = exprExcept(exprInfo);
                break;
            case FOR:
                statement = exprFor(exprInfo);
                break;
            case NOWAIT:
                statement = exprNoWait(exprInfo);
                break;
            case ISNULL:
                statement = exprIsNull(exprInfo);
                break;
            case CASE:
                statement = exprCase(exprInfo);
                break;
            case WHEN:
                statement = exprWhen(exprInfo);
                break;
            case THEN:
                statement = exprThen(exprInfo);
                break;
            case ELSE:
                statement = exprElse(exprInfo);
                break;
            case END:
                statement = exprEnd(exprInfo);
                break;
            case SELECT:
                statement = exprSelect(exprInfo);
                break;
            case FROM:
                statement = exprFrom(exprInfo);
                break;
            case WHERE:
                statement = exprWhere(exprInfo);
                break;
            case HAVING:
                statement = exprHaving(exprInfo);
                break;
            case LIMIT:
                statement = exprLimit(exprInfo);
                break;
            case DISTINCT:
                statement = exprDistinct(exprInfo);
                break;
            case AND:
                statement = exprAnd(exprInfo);
                break;
            case XOR:
                statement = exprXor(exprInfo);
                break;
            case BITAND://&
                statement = exprBitAnd(exprInfo);
                break;
            case BITOR://|
                statement = exprBitOr(exprInfo);
                break;
            case BITXOR://^
                statement = exprBitXor(exprInfo);
                break;
            case OR:
                statement = exprOr(exprInfo);
                break;
            case EQ:
                statement = exprEq(exprInfo);
                break;
            case NULL_SAFE_EQ:
                statement = exprNullSafeEq(exprInfo);
                break;
            case IS:
                statement = exprIs(exprInfo);
                break;
            case IN:
                statement = exprIn(exprInfo);
                break;
            case NOT:
                statement = exprNot(exprInfo);
                break;
            case NULL:
                statement = exprNull(exprInfo);
                break;
            case EXISTS:
                statement = exprExists(exprInfo);
                break;
            case LT:
                statement = exprLt(exprInfo);
                break;
            case LLM:
                statement = exprLlm(exprInfo);
                break;
            case RRM:
                statement = exprRrm(exprInfo);
                break;
            case GT:
                statement = exprGt(exprInfo);
                break;
            case LEQ:
                statement = exprLeq(exprInfo);
                break;
            case GEQ:
                statement = exprGeq(exprInfo);
                break;
            case NEQ:
                statement = exprNeq(exprInfo);
                break;
            case LEFT:
                statement = exprLeft(exprInfo);
                break;
            case GROUP:
                statement = exprGroup(exprInfo);
                break;
            case BY:
                statement = exprBy(exprInfo);
                break;
            case INNER:
                statement = exprInner(exprInfo);
                break;
            case RIGHT:
                statement = exprRight(exprInfo);
                break;
            case CROSS:
                statement = exprCross(exprInfo);
                break;
            case FULL:
                statement = exprFull(exprInfo);
                break;
            case OUTER:
                statement = exprOuter(exprInfo);
                break;
            case NATURAL:
                statement = exprNatural(exprInfo);
                break;
            case JOIN:
                statement = exprJoin(exprInfo);
                break;
            case ADD:
                statement = exprAdd(exprInfo);
                break;
            case SUB:
                statement = exprSub(exprInfo);
                break;
            case STAR:
                statement = exprStar(exprInfo);
                break;
            case DIVIDE:
                statement = exprDivide(exprInfo);
                break;
            case DIV:
                statement = exprDiv(exprInfo);
                break;
            case MOD:
                statement = exprMod(exprInfo);
                break;
            case JSON_ARROW:
                statement = exprJsonArrow(exprInfo);
                break;
            case JSON_UNQUOTE_ARROW:
                statement = exprJsonUnquoteArrow(exprInfo);
                break;
            case INSERT:
                statement = exprInsert(exprInfo);
                break;
            case INTO:
                statement = exprInto(exprInfo);
                break;
            case VALUES:
                statement = exprValues(exprInfo);
                break;
            case BINARY:
                statement = exprBinary(exprInfo);
                break;
            case COLLATE:
                statement = exprCollate(exprInfo);
                break;
            case LATERAL:
                statement = exprLateral(exprInfo);
                break;
            case LITERAL:
                statement = exprLiteral(exprInfo);
                break;
            case LOCK:
                statement = exprLock(exprInfo);
                break;
            case DELETE:
                statement = exprDelete(exprInfo);
                break;
            case CREATE:
                statement = exprCreate(exprInfo);
                break;
            case ALTER:
                statement = exprAlter(exprInfo);
                break;
            case DROP:
                statement = exprDrop(exprInfo);
                break;
            case RENAME:
                statement = exprRename(exprInfo);
                break;
            case LOAD:
                statement = exprLoad(exprInfo);
                break;
            case DATA:
                statement = exprData(exprInfo);
                break;
            case TABLE:
                statement = exprTable(exprInfo);
                break;
            case OUTFILE:
                statement = exprOutfile(exprInfo);
                break;
            case DUMPFILE:
                statement = exprDumpfile(exprInfo);
                break;
            case INFILE:
                statement = exprInfile(exprInfo);
                break;
            case CONCURRENT:
                statement = exprConcurrent(exprInfo);
                break;
            case FIELDS:
                statement = exprFields(exprInfo);
                break;
            case LOW_PRIORITY:
                statement = exprLowPriority(exprInfo);
                break;
            case HIGH_PRIORITY:
                statement = exprHighPriority(exprInfo);
                break;
            case DELAYED:
                statement = exprDelayed(exprInfo);
                break;
            case QUICK:
                statement = exprQuick(exprInfo);
                break;
            case DISTINCTROW:
                statement = exprDistinctRow(exprInfo);
                break;
            case RECURSIVE:
                statement = exprRecursive(exprInfo);
                break;
            case STRAIGHT_JOIN:
                statement = exprStraightJoin(exprInfo);
                break;
            case ANY:
                statement = exprAny(exprInfo);
                break;
            case SOME:
                statement = exprSome(exprInfo);
                break;
            case CURRENT:
                statement = exprCurrent(exprInfo);
                break;
            case ROW:
                statement = exprRow(exprInfo);
                break;
            case ROWS:
                statement = exprRows(exprInfo);
                break;
            case RANGE:
                statement = exprRange(exprInfo);
                break;
            case GROUPS:
                statement = exprGroups(exprInfo);
                break;
            case UNBOUNDED:
                statement = exprUnbounded(exprInfo);
                break;
            case PRECEDING:
                statement = exprPreceding(exprInfo);
                break;
            case FOLLOWING:
                statement = exprFollowing(exprInfo);
                break;
            case SHARE:
                statement = exprShare(exprInfo);
                break;
            case SKIP:
                statement = exprSkip(exprInfo);
                break;
            case LOCKED:
                statement = exprLocked(exprInfo);
                break;
            case OF:
                statement = exprOf(exprInfo);
                break;
            case RETURNING:
                statement = exprReturning(exprInfo);
                break;
            case EMPTY:
                statement = exprEmpty(exprInfo);
                break;
            case DEFAULT:
                statement = exprDefault(exprInfo);
                break;
            case CHARACTER:
                statement = exprCharacter(exprInfo);
                break;
            case LINES:
                statement = exprLines(exprInfo);
                break;
            case TERMINATED:
                statement = exprTerminated(exprInfo);
                break;
            case STARTING:
                statement = exprStarting(exprInfo);
                break;
            case OPTIONALLY:
                statement = exprOptionally(exprInfo);
                break;
            case ENCLOSED:
                statement = exprEnclosed(exprInfo);
                break;
            case ESCAPED:
                statement = exprEscaped(exprInfo);
                break;
            case DUPLICATE:
                statement = exprDuplicate(exprInfo);
                break;
            case MODE:
                statement = exprMode(exprInfo);
                break;
            case BOOLEAN:
                statement = exprBoolean(exprInfo);
                break;
            case LANGUAGE:
                statement = exprLanguage(exprInfo);
                break;
            case QUERY:
                statement = exprQuery(exprInfo);
                break;
            case EXPANSION:
                statement = exprExpansion(exprInfo);
                break;
            case BOTH:
                statement = exprBoth(exprInfo);
                break;
            case LEADING:
                statement = exprLeading(exprInfo);
                break;
            case TRAILING:
                statement = exprTrailing(exprInfo);
                break;
            case NESTED:
                statement = exprNested(exprInfo);
                break;
            case PATH:
                statement = exprPath(exprInfo);
                break;
            case ERROR:
                statement = exprError(exprInfo);
                break;
            case VALUE:
                statement = exprValue(exprInfo);
                break;
            case ROLLUP:
                statement = exprRollup(exprInfo);
                break;
            case JSON:
                statement = exprJson(exprInfo);
                break;
            case SQL_SMALL_RESULT:
                statement = exprSqlSmallResult(exprInfo);
                break;
            case SQL_BIG_RESULT:
                statement = exprSqlBigResult(exprInfo);
                break;
            case SQL_BUFFER_RESULT:
                statement = exprSqlBufferResult(exprInfo);
                break;
            case SQL_NO_CACHE:
                statement = exprSqlNoCache(exprInfo);
                break;
            case SQL_CACHE:
                statement = exprSqlCache(exprInfo);
                break;
            case SQL_CALC_FOUND_ROWS:
                statement = exprSqlCalcFoundRows(exprInfo);
                break;
            case POSITION:
                statement = exprPosition(exprInfo);
                break;
            case ACTION:
                statement = exprAction(exprInfo);
                break;
            case AFTER:
                statement = exprAfter(exprInfo);
                break;
            case ALGORITHM:
                statement = exprAlgorithm(exprInfo);
                break;
            case ALWAYS:
                statement = exprAlways(exprInfo);
                break;
            case AUTO_INCREMENT:
                statement = exprAutoIncrement(exprInfo);
                break;
            case CASCADE:
                statement = exprCascade(exprInfo);
                break;
            case CASCADED:
                statement = exprCascaded(exprInfo);
                break;
            case CHANGE:
                statement = exprChange(exprInfo);
                break;
            case CHARSET:
                statement = exprCharset(exprInfo);
                break;
            case CHECK:
                statement = exprCheck(exprInfo);
                break;
            case COLUMN:
                statement = exprColumn(exprInfo);
                break;
            case COLUMNS:
                statement = exprColumns(exprInfo);
                break;
            case COMMENT:
                statement = exprComment(exprInfo);
                break;
            case CONSTRAINT:
                statement = exprConstraint(exprInfo);
                break;
            case DATABASE:
                statement = exprDatabase(exprInfo);
                break;
            case DEFINER:
                statement = exprDefiner(exprInfo);
                break;
            case ENCRYPTION:
                statement = exprEncryption(exprInfo);
                break;
            case ENFORCED:
                statement = exprEnforced(exprInfo);
                break;
            case ENGINE:
                statement = exprEngine(exprInfo);
                break;
            case ENGINE_ATTRIBUTE:
                statement = exprEngineAttribute(exprInfo);
                break;
            case FIRST:
                statement = exprFirst(exprInfo);
                break;
            case FOREIGN:
                statement = exprForeign(exprInfo);
                break;
            case FULLTEXT:
                statement = exprFullText(exprInfo);
                break;
            case GENERATED:
                statement = exprGenerated(exprInfo);
                break;
            case HASH:
                statement = exprHash(exprInfo);
                break;
            case INDEX:
                statement = exprIndex(exprInfo);
                break;
            case INVISIBLE:
                statement = exprInvisible(exprInfo);
                break;
            case KEY:
                statement = exprKey(exprInfo);
                break;
            case KEY_BLOCK_SIZE:
                statement = exprKeyBlockSize(exprInfo);
                break;
            case LESS:
                statement = exprLess(exprInfo);
                break;
            case LINEAR:
                statement = exprLinear(exprInfo);
                break;
            case LIST:
                statement = exprList(exprInfo);
                break;
            case LOCAL:
                statement = exprLocal(exprInfo);
                break;
            case MAXVALUE:
                statement = exprMaxValue(exprInfo);
                break;
            case MODIFY:
                statement = exprModify(exprInfo);
                break;
            case NO:
                statement = exprNo(exprInfo);
                break;
            case OPTION:
                statement = exprOption(exprInfo);
                break;
            case PARSER:
                statement = exprParser(exprInfo);
                break;
            case PARTITIONS:
                statement = exprPartitions(exprInfo);
                break;
            case PRECISION:
                statement = exprPrecision(exprInfo);
                break;
            case PRIMARY:
                statement = exprPrimary(exprInfo);
                break;
            case REFERENCES:
                statement = exprReferences(exprInfo);
                break;
            case REORGANIZE:
                statement = exprReorganize(exprInfo);
                break;
            case RESTRICT:
                statement = exprRestrict(exprInfo);
                break;
            case ROW_FORMAT:
                statement = exprRowFormat(exprInfo);
                break;
            case SCHEMA:
                statement = exprSchema(exprInfo);
                break;
            case SECONDARY_ENGINE_ATTRIBUTE:
                statement = exprSecondaryEngineAttribute(exprInfo);
                break;
            case SECURITY:
                statement = exprSecurity(exprInfo);
                break;
            case SPATIAL:
                statement = exprSpatial(exprInfo);
                break;
            case SQL:
                statement = exprSql(exprInfo);
                break;
            case STORED:
                statement = exprStored(exprInfo);
                break;
            case TEMPORARY:
                statement = exprTemporary(exprInfo);
                break;
            case THAN:
                statement = exprThan(exprInfo);
                break;
            case TO:
                statement = exprTo(exprInfo);
                break;
            case UNIQUE:
                statement = exprUnique(exprInfo);
                break;
            case VARYING:
                statement = exprVarying(exprInfo);
                break;
            case VIEW:
                statement = exprView(exprInfo);
                break;
            case VIRTUAL:
                statement = exprVirtual(exprInfo);
                break;
            case VISIBLE:
                statement = exprVisible(exprInfo);
                break;
            case WITHOUT:
                statement = exprWithout(exprInfo);
                break;
            case ZEROFILL:
                statement = exprZerofill(exprInfo);
                break;
            case ZONE:
                statement = exprZone(exprInfo);
                break;
            case UPDATE:
                statement = exprUpdate(exprInfo);
                break;
            case SET:
                statement = exprSet(exprInfo);
                break;
            case ROW_NUMBER:
                statement = exprRowNumber(exprInfo);
                break;
            case OVER:
                statement = exprOver(exprInfo);
                break;
            case PARTITION:
                statement = exprPartition(exprInfo);
                break;
            case INVOKER:
                statement = exprInvoker(exprInfo);
                break;
            case SEMICOLON:
                statement = exprSemicolon(exprInfo);
                break;
            case IGNORE:
                statement = exprIgnore(exprInfo);
                break;
            case TO_CHAR:
                statement = exprToChar(exprInfo);
                break;
            case TO_NUMBER:
                statement = exprToNumber(exprInfo);
                break;
            case TO_DATE:
                statement = exprToDate(exprInfo);
                break;
            case TO_TIMESTAMP:
                statement = exprToTimeStamp(exprInfo);
                break;
            case JSON_EXTRACT:
                statement = exprJsonExtract(exprInfo);
                break;
            case JSON_UNQUOTE:
                statement = exprJsonUnquote(exprInfo);
                break;
            case JSON_OBJECT:
                statement = exprJsonObject(exprInfo);
                break;
            case JSON_ARRAY:
                statement = exprJsonArray(exprInfo);
                break;
            case JSON_ARRAYAGG:
                statement = exprJsonArrayAgg(exprInfo);
                break;
            case JSON_VALUE:
                statement = exprJsonValue(exprInfo);
                break;
            case JSON_TABLE:
                statement = exprJsonTable(exprInfo);
                break;
            case MATCH:
                statement = exprMatch(exprInfo);
                break;
            case WINDOW:
                statement = exprWindow(exprInfo);
                break;
            case USING:
                statement = exprUsing(exprInfo);
                break;
            case ACC:
                statement = exprAcc(exprInfo);
                break;
            default:
                statement = exprNil(exprInfo);
                break;
        }
        return statement;
    }

    protected Statement exprSingleMark(ExprInfo exprInfo) throws AntlrException {
        return exprSymbol(exprInfo);
    }

    protected Statement exprMark(ExprInfo exprInfo) throws AntlrException {
        return exprSymbol(exprInfo);
    }

    protected Statement exprUnion(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprIntersect(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprExcept(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprFor(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprNoWait(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprOffSet(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprInvoker(ExprInfo exprInfo) throws AntlrException {
        return exprNil(exprInfo);
    }

    protected Statement exprSemicolon(ExprInfo exprInfo) throws AntlrException {
        return exprNil(exprInfo);
    }

    protected Statement exprRepeat(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprSin(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprSpace(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprLpad(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprRpad(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprInterval(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprAll(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprBetween(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprSet(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprRowNumber(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprOver(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprPartition(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprUpdate(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprDelete(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprCreate(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprAlter(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprDrop(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprRename(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprLoad(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprTable(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprOutfile(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprDumpfile(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprInfile(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprLowPriority(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprHighPriority(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprDelayed(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprQuick(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprDistinctRow(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprRecursive(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprStraightJoin(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprAny(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprSome(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprCurrent(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprRow(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprRows(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprRange(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprGroups(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprUnbounded(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprPreceding(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprFollowing(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprShare(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprSkip(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprLocked(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprOf(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprReturning(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprEmpty(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprDefault(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprCharacter(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprLines(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprTerminated(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprStarting(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprOptionally(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprEnclosed(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprEscaped(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprDuplicate(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprMode(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprBoolean(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprLanguage(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprQuery(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprExpansion(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprBoth(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprLeading(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprTrailing(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprPosition(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprAction(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprAfter(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprAlgorithm(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprAlways(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprAutoIncrement(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprCascade(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprCascaded(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprChange(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprCharset(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprCheck(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprColumn(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprColumns(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprComment(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprConstraint(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprDatabase(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprDefiner(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprEncryption(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprEnforced(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprEngine(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprEngineAttribute(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprFirst(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprForeign(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprFullText(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprGenerated(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprHash(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprIndex(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprInvisible(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprKey(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprKeyBlockSize(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprLess(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprLinear(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprList(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprLocal(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprMaxValue(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprModify(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprNo(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprOption(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprParser(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprPartitions(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprPrecision(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprPrimary(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprReferences(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprReorganize(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprRestrict(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprRowFormat(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprSchema(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprSecondaryEngineAttribute(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprSecurity(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprSpatial(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprSql(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprStored(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprTemporary(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprThan(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprTo(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprUnique(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprVarying(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprView(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprVirtual(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprVisible(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprWithout(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprZerofill(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprZone(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprValues(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprInto(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprInsert(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprAsc(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprDesc(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprHaving(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprLimit(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprGroup(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprBy(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprInner(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprOn(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprLike(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprSounds(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprMember(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprEscape(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprRegExp(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprAcc(ExprInfo exprInfo) throws AntlrException {
        return exprNil(exprInfo);
    }

    protected Statement exprGeq(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprLeq(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprDivide(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprStar(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprSub(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprAdd(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprOper(ExprInfo exprInfo) throws AntlrException {
        return exprNil(exprInfo);
    }

    protected Statement exprEnd(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprElse(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprThen(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprRBrace(ExprInfo exprInfo) throws AntlrException {
        return exprNil(exprInfo);
    }

    protected Statement exprLBrace(ExprInfo exprInfo) throws AntlrException {
        return exprNil(exprInfo);
    }

    protected Statement exprIsNull(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprNullIf(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprIf(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprIfNull(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprConcat(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprGroupConcat(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprFindInSet(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprCoalesce(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprConvert(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprCast(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprChar(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprUnixTimeStamp(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprFromUnixTime(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprDate(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprTimeStamp(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprDateTime(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprSigned(ExprInfo exprInfo) throws AntlrException {
        return exprNil(exprInfo);
    }

    protected Statement exprUnSigned(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprInteger(ExprInfo exprInfo) throws AntlrException {
        return exprNil(exprInfo);
    }

    protected Statement exprDecimal(ExprInfo exprInfo) throws AntlrException {
        return exprNil(exprInfo);
    }

    protected Statement exprYear(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprStrToDate(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprWeekOfYear(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprWeek(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprWeekDay(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprTime(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprSecond(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprQuarter(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprNow(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprSysDate(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprMonth(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprMinute(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprLastDay(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprHour(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprDayOfYear(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprDayOfWeek(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprDay(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprDateFormat(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprExtract(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprDateAdd(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprDateSub(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprDateDiff(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprCurDate(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprCurrentDate(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprCurTime(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprCurrentTime(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprOrder(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprTruncate(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprTan(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprSum(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprSqrt(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprSign(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprRound(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprRand(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprPow(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprPower(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprPi(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprMod(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprDiv(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprJsonArrow(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprJsonUnquoteArrow(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprMin(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprMax(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprLog2(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprLog10(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprLog(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprLn(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprFloor(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprExp(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprCount(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprCot(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprCos(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprCeil(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprCeiling(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprAtan(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprAsin(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprAcos(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprAvg(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprAbs(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprUcase(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprUpper(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprTrim(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprSubStr(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprStrcmp(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprSeparator(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprRtrim(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprReverse(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprReplace(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprLtrim(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprLcase(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprLower(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprInstr(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprLocate(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprConcatWs(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprCharLength(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprLength(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprAscii(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprJoin(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprOuter(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprNatural(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprCross(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprFull(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprRight(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprLeft(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }


    protected Statement exprNeq(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprGt(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprLt(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprLlm(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprRrm(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprIs(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprIn(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprNot(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprNull(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprExists(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprEq(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprNullSafeEq(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprOr(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprXor(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprAnd(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprBitAnd(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprBitOr(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprBitXor(ExprInfo exprInfo) throws AntlrException {
        return exprOper(exprInfo);
    }

    protected Statement exprWhere(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprWhen(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprCase(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprMyFunction(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprKeyWord(ExprInfo exprInfo) throws AntlrException {
        return exprNil(exprInfo);
    }

    protected Statement exprFunction(ExprInfo exprInfo) throws AntlrException {
        return exprNil(exprInfo);
    }

    /**
     * 规约，如果本语法器可以解析单词，调用解析单词函数，
     * 否则如果本次可以规约，则进行规约，
     * 否则抛异常
     *
     * @param exprInfo 单词信息
     * @return 抽象树
     * @throws AntlrException
     */
    protected Statement exprNil(ExprInfo exprInfo) throws AntlrException {
        if (self) {
            return exprSelf(exprInfo);
        } else if (acceptList.lastIndexOf(ExprType.NIL) >= 0) {
            return nil();
        } else {
            return exprErr(exprInfo);
        }
    }

    protected Statement exprErr(ExprInfo exprInfo) throws AntlrException {
        Set<ExprType> exprTypeSet = new HashSet<>(acceptList);
        if (exprTypeSet.contains(ExprType.HELP)) {
            SqlExpr sqlExpr = this;
            while (sqlExpr instanceof HelperExpr) {
                HelperExpr helperExpr = (HelperExpr) sqlExpr;
                exprTypeSet.addAll(helperExpr.acceptList);
                sqlExpr = helperExpr.helper.helper();
            }
            exprTypeSet.remove(ExprType.HELP);
        }
        String word = exprInfo.getInfo();
        // ACC 是内部的文件结束符，对用户展示为"语句结束"
        if (exprInfo.getExprType() == ExprType.ACC) {
            word = "语句结束";
        }
        int position = exprInfo.getStart();
        StringBuilder message = new StringBuilder();
        message.append("SQL语法错误：出现无法识别的").append(word.equals("语句结束") ? "" : "单词'").append(word);
        if (!word.equals("语句结束")) {
            message.append("'");
        }
        String allowed = formatAllowedTypes(exprTypeSet);
        if (!allowed.isEmpty()) {
            message.append("，此处允许的语法：").append(allowed);
        }
        // 抛出时 message 即包含 SQL 原文与 ^ 定位标记，保证异常链任意一层取 message 都带定位信息
        String source = exprReader.getSource();
        throw new AntlrException(AntlrException.format(message.toString(), source, position), source, position);
    }

    /**
     * 精简允许的语法列表：过滤掉函数等噪音项，过长的列表截断展示，避免掩盖关键报错。
     */
    private String formatAllowedTypes(Set<ExprType> exprTypeSet) {
        if (exprTypeSet == null || exprTypeSet.isEmpty()) {
            return "";
        }
        // 去掉 ACC（结束符）与函数类，保留对定位有意义的语法关键字
        Set<ExprType> meaningful = new LinkedHashSet<>();
        for (ExprType type : exprTypeSet) {
            if (type == null || type == ExprType.ACC || type == ExprType.NIL || ExprUtil.isFunction(type)) {
                continue;
            }
            meaningful.add(type);
        }
        if (meaningful.isEmpty()) {
            return "";
        }
        final int limit = 8;
        StringBuilder sb = new StringBuilder();
        int i = 0;
        for (ExprType type : meaningful) {
            if (i >= limit) {
                break;
            }
            if (i > 0) {
                sb.append(", ");
            }
            sb.append(type.name());
            i++;
        }
        if (meaningful.size() > limit) {
            sb.append(" 等").append(meaningful.size()).append("种");
        }
        return sb.toString();
    }

    protected Statement exprSelf(ExprInfo exprInfo) throws AntlrException {
        throw new AntlrException(this.getClass().getSimpleName() + "未实现'" + exprInfo.getExprType() + "'");
    }


    protected Statement exprDistinct(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprFrom(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprSelect(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprAs(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprWith(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprComma(ExprInfo exprInfo) throws AntlrException {
        return exprNil(exprInfo);
    }

    protected Statement exprSymbol(ExprInfo exprInfo) throws AntlrException {
        return exprNil(exprInfo);
    }

    protected Statement exprLetter(ExprInfo exprInfo) throws AntlrException {
        return exprSymbol(exprInfo);
    }

    protected Statement exprNumber(ExprInfo exprInfo) throws AntlrException {
        return exprSymbol(exprInfo);
    }

    protected Statement exprStr(ExprInfo exprInfo) throws AntlrException {
        return exprSymbol(exprInfo);
    }

    protected Statement exprJavaStr(ExprInfo exprInfo) throws AntlrException {
        return exprSymbol(exprInfo);
    }

    protected Statement exprFloat(ExprInfo exprInfo) throws AntlrException {
        return exprNil(exprInfo);
    }

    protected Statement exprInt(ExprInfo exprInfo) throws AntlrException {
        return exprNil(exprInfo);
    }

    protected Statement exprDouble(ExprInfo exprInfo) throws AntlrException {
        return exprNil(exprInfo);
    }

    protected Statement exprDot(ExprInfo exprInfo) throws AntlrException {
        return exprNil(exprInfo);
    }

    protected Statement exprIgnore(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprToChar(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprData(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprConcurrent(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprFields(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprNested(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprPath(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprError(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprValue(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprRollup(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprJson(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprSqlSmallResult(ExprInfo exprInfo)
            throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprSqlBigResult(ExprInfo exprInfo)
            throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprSqlBufferResult(ExprInfo exprInfo)
            throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprSqlNoCache(ExprInfo exprInfo)
            throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprSqlCache(ExprInfo exprInfo)
            throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprSqlCalcFoundRows(ExprInfo exprInfo)
            throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprToNumber(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprToDate(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprToTimeStamp(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprJsonExtract(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprJsonUnquote(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprJsonObject(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprJsonArray(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprJsonArrayAgg(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprJsonValue(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprJsonTable(ExprInfo exprInfo) throws AntlrException {
        return exprFunction(exprInfo);
    }

    protected Statement exprMatch(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprBinary(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprCollate(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprLateral(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprLiteral(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprLock(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprWindow(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected Statement exprUsing(ExprInfo exprInfo) throws AntlrException {
        return exprKeyWord(exprInfo);
    }

    protected abstract Statement nil();

    protected boolean exprBefore(ExprType exprType) {
        return self = acceptList.contains(exprType);
    }

    public SqlExpr setExprTypes(ExprType... exprTypes) {
        if (!acceptList.isEmpty()) {
            acceptList.clear();
        }
        acceptList.addAll(Arrays.asList(exprTypes));
        return this;
    }

    public SqlExpr addExprTypes(ExprType... exprTypes) {
        acceptList.addAll(Arrays.asList(exprTypes));
        return this;
    }

    protected String name() {
        return this.getClass().getSimpleName();
    }
}
