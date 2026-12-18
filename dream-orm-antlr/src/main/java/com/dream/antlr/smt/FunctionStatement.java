package com.dream.antlr.smt;

/**
 * SQL 函数调用 AST 基类。
 * 保存函数参数表达式，并由内部子类标识函数语义，供目标方言选择翻译规则。
 */
public abstract class FunctionStatement extends Statement {

    protected Statement paramsStatement;

    protected String functionName;

    public String getFunctionName() {
        return functionName;
    }

    public void setFunctionName(String functionName) {
        this.functionName = functionName;
    }

    public Statement getParamsStatement() {
        return paramsStatement;
    }

    public void setParamsStatement(Statement paramsStatement) {
        this.paramsStatement = paramsStatement;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(paramsStatement);
    }

    @Override
    public FunctionStatement clone() {
        FunctionStatement functionStatement = (FunctionStatement) super.clone();
        functionStatement.setParamsStatement(clone(paramsStatement));
        functionStatement.setFunctionName(functionName);
        return functionStatement;
    }

    /**
     * ASCII 函数调用 AST。
     */
    public static class AsciiStatement extends FunctionStatement {

    }

    /**
     * CHAR_LENGTH 函数调用 AST。
     */
    public static class CharLengthStatement extends FunctionStatement {

    }

    /**
     * LENGTH 函数调用 AST。
     */
    public static class LengthStatement extends FunctionStatement {

    }

    /**
     * CONCAT 字符串拼接函数调用 AST。
     */
    public static class ConcatStatement extends FunctionStatement {

    }

    /**
     * GROUP_CONCAT 聚合函数调用 AST。
     * 保存 DISTINCT/ALL、排序表达式及自定义分隔符。
     */
    public static class GroupConcatStatement extends FunctionStatement {
        private boolean distinct = false;
        private boolean all = false;
        private Statement order;
        private Statement separator;

        public boolean isDistinct() {
            return distinct;
        }

        public void setDistinct(boolean distinct) {
            this.distinct = distinct;
        }

        public boolean isAll() {
            return all;
        }

        public void setAll(boolean all) {
            this.all = all;
        }

        public Statement getOrder() {
            return order;
        }

        public void setOrder(Statement order) {
            this.order = order;
        }

        public Statement getSeparator() {
            return separator;
        }

        public void setSeparator(Statement separator) {
            this.separator = separator;
        }

        @Override
        public GroupConcatStatement clone() {
            GroupConcatStatement groupConcatStatement = (GroupConcatStatement) super.clone();
            groupConcatStatement.setDistinct(distinct);
            groupConcatStatement.setAll(all);
            groupConcatStatement.setOrder(clone(order));
            groupConcatStatement.setSeparator(clone(separator));
            return groupConcatStatement;
        }
    }

    /**
     * FIND_IN_SET 逗号列表查找函数调用 AST。
     */
    public static class FindInSetStatement extends FunctionStatement {

    }

    /**
     * COALESCE 空值回退函数调用 AST。
     */
    public static class CoalesceStatement extends FunctionStatement {

    }

    /**
     * CONCAT_WS 带分隔符字符串拼接函数调用 AST。
     */
    public static class ConcatWsStatement extends FunctionStatement {

    }

    /**
     * INSTR 字符串位置函数调用 AST。
     */
    public static class InStrStatement extends FunctionStatement {

    }

    /**
     * LOCATE 子串位置函数调用 AST。
     */
    public static class LocateStatement extends FunctionStatement {

    }

    /**
     * LCASE 转小写函数调用 AST。
     */
    public static class LcaseStatement extends FunctionStatement {

    }

    /**
     * LOWER 转小写函数调用 AST。
     */
    public static class LowerStatement extends FunctionStatement {

    }

    /**
     * LEFT 左侧截取函数调用 AST。
     */
    public static class LeftStatement extends FunctionStatement {

    }

    /**
     * REPEAT 字符串重复函数调用 AST。
     */
    public static class RepeatStatement extends FunctionStatement {

    }

    /**
     * RIGHT 右侧截取函数调用 AST。
     */
    public static class RightStatement extends FunctionStatement {

    }


    /**
     * LTRIM 去除左侧空格函数调用 AST。
     */
    public static class LtrimStatement extends FunctionStatement {

    }


    /**
     * REVERSE 字符串反转函数调用 AST。
     */
    public static class ReverseStatement extends FunctionStatement {

    }

    /**
     * REPLACE 文本替换函数调用 AST。
     */
    public static class ReplaceStatement extends FunctionStatement {

    }

    /**
     * RTRIM 去除右侧空格函数调用 AST。
     */
    public static class RtrimStatement extends FunctionStatement {

    }

    /**
     * STRCMP 字符串比较函数调用 AST。
     */
    public static class StrcmpStatement extends FunctionStatement {

    }

    /**
     * SUBSTR/SUBSTRING 子串截取函数调用 AST。
     */
    public static class SubStrStatement extends FunctionStatement {

    }

    /**
     * TRIM 去除两侧空格函数调用 AST。
     */
    public static class TrimStatement extends FunctionStatement {
        private String mode;
        private Statement removal;
        private Statement source;

        public String getMode() {
            return mode;
        }

        public void setMode(String mode) {
            this.mode = mode;
        }

        public Statement getRemoval() {
            return removal;
        }

        public void setRemoval(Statement removal) {
            this.removal = removal;
        }

        public Statement getSource() {
            return source;
        }

        public void setSource(Statement source) {
            this.source = source;
        }

        public boolean isSpecialSyntax() {
            return source != null;
        }

        @Override
        protected Boolean isNeedInnerCache() {
            return isNeedInnerCache(paramsStatement, removal, source);
        }

        @Override
        public TrimStatement clone() {
            TrimStatement clone = (TrimStatement) super.clone();
            clone.setMode(mode);
            clone.setRemoval(clone(removal));
            clone.setSource(clone(source));
            return clone;
        }
    }

    /**
     * UCASE 转大写函数调用 AST。
     */
    public static class UcaseStatement extends FunctionStatement {

    }

    /**
     * UPPER 转大写函数调用 AST。
     */
    public static class UpperStatement extends FunctionStatement {

    }

    /**
     * ABS 绝对值函数调用 AST。
     */
    public static class AbsStatement extends FunctionStatement {

    }

    /**
     * AVG 平均值聚合函数调用 AST。
     */
    public static class AvgStatement extends FunctionStatement {

    }

    /**
     * ACOS 反余弦函数调用 AST。
     */
    public static class AcosStatement extends FunctionStatement {

    }

    /**
     * ASIN 反正弦函数调用 AST。
     */
    public static class AsinStatement extends FunctionStatement {

    }

    /**
     * ATAN 反正切函数调用 AST。
     */
    public static class AtanStatement extends FunctionStatement {

    }

    /**
     * ATAN2 双参数反正切函数调用 AST。
     */
    public static class Atan2Statement extends FunctionStatement {

    }

    /**
     * CEIL 向上取整函数调用 AST。
     */
    public static class CeilStatement extends FunctionStatement {

    }

    /**
     * CEILING 向上取整函数调用 AST。
     */
    public static class CeilingStatement extends FunctionStatement {
    }

    /**
     * COS 余弦函数调用 AST。
     */
    public static class CosStatement extends FunctionStatement {

    }

    /**
     * COT 余切函数调用 AST。
     */
    public static class CotStatement extends FunctionStatement {

    }

    /**
     * COUNT 计数聚合函数调用 AST。
     */
    public static class CountStatement extends FunctionStatement {

    }

    /**
     * EXP 自然指数函数调用 AST。
     */
    public static class ExpStatement extends FunctionStatement {

    }

    /**
     * FLOOR 向下取整函数调用 AST。
     */
    public static class FloorStatement extends FunctionStatement {
    }

    /**
     * LN 自然对数函数调用 AST。
     */
    public static class LnStatement extends FunctionStatement {
    }

    /**
     * LOG 对数函数调用 AST。
     */
    public static class LogStatement extends FunctionStatement {

    }

    /**
     * LOG2 以 2 为底对数函数调用 AST。
     */
    public static class Log2Statement extends FunctionStatement {

    }

    /**
     * LOG10 以 10 为底对数函数调用 AST。
     */
    public static class Log10Statement extends FunctionStatement {

    }

    /**
     * MAX 最大值聚合函数调用 AST。
     */
    public static class MaxStatement extends FunctionStatement {

    }

    /**
     * MIN 最小值聚合函数调用 AST。
     */
    public static class MinStatement extends FunctionStatement {


    }

    /**
     * MOD 取模函数调用 AST。
     */
    public static class ModStatement extends FunctionStatement {


    }

    /**
     * PI 圆周率常量函数调用 AST。
     */
    public static class PiStatement extends FunctionStatement {


    }

    /**
     * POW 幂运算函数调用 AST。
     */
    public static class PowStatement extends FunctionStatement {


    }

    /**
     * POWER 幂运算函数调用 AST。
     */
    public static class PowerStatement extends FunctionStatement {


    }

    /**
     * RAND 随机数函数调用 AST，可包含可选种子。
     */
    public static class RandStatement extends FunctionStatement {


    }

    /**
     * ROUND 四舍五入函数调用 AST。
     */
    public static class RoundStatement extends FunctionStatement {


    }

    /**
     * SIGN 符号函数调用 AST。
     */
    public static class SignStatement extends FunctionStatement {


    }

    /**
     * SQRT 平方根函数调用 AST。
     */
    public static class SqrtStatement extends FunctionStatement {


    }

    /**
     * SUM 求和聚合函数调用 AST。
     */
    public static class SumStatement extends FunctionStatement {


    }

    /**
     * TAN 正切函数调用 AST。
     */
    public static class TanStatement extends FunctionStatement {


    }

    /**
     * TRUNCATE 数值截断函数调用 AST。
     */
    public static class TruncateStatement extends FunctionStatement {


    }

    /**
     * DATE_ADD 日期加法函数调用 AST。
     */
    public static class DateAddStatement extends FunctionStatement {


    }

    /**
     * DATE_SUB 日期减法函数调用 AST。
     */
    public static class DateSubStatement extends FunctionStatement {


    }

    /**
     * DATE_FORMAT 日期格式化函数调用 AST。
     */
    public static class DateForMatStatement extends FunctionStatement {

    }

    /**
     * EXTRACT(unit FROM expr) 函数调用 AST。
     */
    public static class ExtractStatement extends FunctionStatement {
        private Statement statement;

        public Statement getStatement() {
            return statement;
        }

        public void setStatement(Statement statement) {
            this.statement = statement;
        }

        @Override
        public ExtractStatement clone() {
            ExtractStatement extractStatement = (ExtractStatement) super.clone();
            extractStatement.setStatement(clone(statement));
            return extractStatement;
        }

        /**
         * EXTRACT(YEAR FROM expr) 专用 AST。
         */
        public static class YearExtractStatement extends ExtractStatement {

        }

        /**
         * EXTRACT(QUARTER FROM expr) 专用 AST。
         */
        public static class QuarterExtractStatement extends ExtractStatement {

        }

        /**
         * EXTRACT(MONTH FROM expr) 专用 AST。
         */
        public static class MonthExtractStatement extends ExtractStatement {

        }

        /**
         * EXTRACT(WEEK FROM expr) 专用 AST。
         */
        public static class WeekExtractStatement extends ExtractStatement {

        }

        /**
         * EXTRACT(DAY FROM expr) 专用 AST。
         */
        public static class DayExtractStatement extends ExtractStatement {

        }

        /**
         * EXTRACT(HOUR FROM expr) 专用 AST。
         */
        public static class HourExtractStatement extends ExtractStatement {

        }

        /**
         * EXTRACT(MINUTE FROM expr) 专用 AST。
         */
        public static class MinuteExtractStatement extends ExtractStatement {

        }

        /**
         * EXTRACT(SECOND FROM expr) 专用 AST。
         */
        public static class SecondExtractStatement extends ExtractStatement {

        }
    }

    /**
     * STR_TO_DATE 字符串转日期函数调用 AST。
     */
    public static class StrToDateStatement extends FunctionStatement {

    }

    /**
     * CURDATE 当前日期函数调用 AST。
     */
    public static class CurDateStatement extends FunctionStatement {

    }

    /**
     * CURRENT_DATE 当前日期函数调用 AST。
     */
    public static class CurrentDateStatement extends FunctionStatement {

    }

    /**
     * CURTIME 当前时间函数调用 AST。
     */
    public static class CurTimeStatement extends FunctionStatement {

    }

    /**
     * CURRENT_TIME 当前时间函数调用 AST。
     */
    public static class CurrentTimeStatement extends FunctionStatement {

    }

    /**
     * DATEDIFF 日期差函数调用 AST。
     */
    public static class DateDiffStatement extends FunctionStatement {

    }

    /**
     * DAY 日期天数提取函数调用 AST。
     */
    public static class DayStatement extends FunctionStatement {

    }


    /**
     * DAYOFWEEK 星期索引函数调用 AST。
     */
    public static class DayOfWeekStatement extends FunctionStatement {

    }

    /**
     * DAYOFYEAR 年内天数函数调用 AST。
     */
    public static class DayOfYearStatement extends FunctionStatement {

    }

    /**
     * HOUR 小时提取函数调用 AST。
     */
    public static class HourStatement extends FunctionStatement {

    }

    /**
     * LAST_DAY 月末日期函数调用 AST。
     */
    public static class LastDayStatement extends FunctionStatement {

    }

    /**
     * MINUTE 分钟提取函数调用 AST。
     */
    public static class MinuteStatement extends FunctionStatement {

    }

    /**
     * MONTH 月份提取函数调用 AST。
     */
    public static class MonthStatement extends FunctionStatement {
    }


    /**
     * DATE 日期提取函数调用 AST。
     */
    public static class DateStatement extends FunctionStatement {

    }

    /**
     * TIMESTAMP 时间戳函数调用 AST。
     */
    public static class TimeStampStatement extends FunctionStatement {

    }

    /**
     * NOW 当前日期时间函数调用 AST。
     */
    public static class NowStatement extends FunctionStatement {

    }

    /**
     * SYSDATE 当前日期时间函数调用 AST。
     */
    public static class SysDateStatement extends FunctionStatement {

    }

    /**
     * QUARTER 季度提取函数调用 AST。
     */
    public static class QuarterStatement extends FunctionStatement {

    }

    /**
     * SECOND 秒提取函数调用 AST。
     */
    public static class SecondStatement extends FunctionStatement {

    }

    /**
     * WEEKDAY 星期索引函数调用 AST。
     */
    public static class WeekDayStatement extends FunctionStatement {

    }

    /**
     * WEEKOFYEAR 年内周序号函数调用 AST。
     */
    public static class WeekOfYearStatement extends FunctionStatement {

    }

    /**
     * YEAR 年份提取函数调用 AST。
     */
    public static class YearStatement extends FunctionStatement {

    }


    /**
     * IFNULL 空值替换函数调用 AST。
     */
    public static class IfNullStatement extends FunctionStatement {

    }

    /**
     * IF 条件函数调用 AST。
     */
    public static class IfStatement extends FunctionStatement {

    }

    /**
     * ISNULL 空值判断函数调用 AST。
     */
    public static class IsNullStatement extends FunctionStatement {

    }

    /**
     * LPAD 左侧填充函数调用 AST。
     */
    public static class LpadStatement extends FunctionStatement {
    }

    /**
     * RPAD 右侧填充函数调用 AST。
     */
    public static class RpadStatement extends FunctionStatement {
    }

    /**
     * NULLIF 条件空值函数调用 AST。
     */
    public static class NullIfStatement extends FunctionStatement {
    }

    /**
     * CONVERT 类型转换函数调用 AST。
     */
    public static class ConvertStatement extends FunctionStatement {
    }

    /**
     * CAST 类型转换函数调用 AST。
     */
    public static class CastStatement extends FunctionStatement {
    }

    /**
     * SPACE 空格字符串函数调用 AST。
     */
    public static class SpaceStatement extends FunctionStatement {

    }

    /**
     * SIN 正弦函数调用 AST。
     */
    public static class SinStatement extends FunctionStatement {

    }

    /**
     * DECIMAL 数值转换函数调用 AST。
     */
    public static class DecimalStatement extends FunctionStatement {

    }

    /**
     * UNIX_TIMESTAMP 时间戳转换函数调用 AST。
     */
    public static class UnixTimeStampStatement extends FunctionStatement {

    }

    /**
     * FROM_UNIXTIME 时间戳转日期函数调用 AST。
     */
    public static class FromUnixTimeStatement extends FunctionStatement {

    }

    /**
     * ROW_NUMBER 窗口排名函数调用 AST。
     */
    public static class RowNumberStatement extends FunctionStatement {

    }

    /**
     * TO_CHAR 字符格式化函数调用 AST。
     */
    public static class ToCharStatement extends FunctionStatement {

    }

    /**
     * TO_NUMBER 数值转换函数调用 AST。
     */
    public static class ToNumberStatement extends FunctionStatement {
    }

    /**
     * TO_DATE 日期转换函数调用 AST。
     */
    public static class ToDateStatement extends FunctionStatement {

    }

    /**
     * TO_TIMESTAMP 时间戳转换函数调用 AST。
     */
    public static class ToTimeStampStatement extends FunctionStatement {

    }

    /**
     * JSON_EXTRACT 函数调用 AST。
     */
    public static class JsonExtractStatement extends FunctionStatement {

    }

    /**
     * JSON_UNQUOTE 函数调用 AST。
     */
    public static class JsonUnquoteStatement extends FunctionStatement {

    }

    /**
     * JSON_OBJECT 函数调用 AST。
     */
    public static class JsonObjectStatement extends FunctionStatement {

    }

    /**
     * JSON_ARRAY 函数调用 AST。
     */
    public static class JsonArrayStatement extends FunctionStatement {

    }

    /**
     * JSON_ARRAYAGG 聚合函数调用 AST。
     */
    public static class JsonArrayAggStatement extends FunctionStatement {

    }

    /**
     * 特殊的函数，目的是把concat(a,b,c,...,d)形式，在oracle环境下翻译成a||b||c||...||d用函数表示
     */
    /**
     * 仅透传参数的内部函数节点，用于简化方言模板输出。
     */
    public static class ReturnParameterStatement extends FunctionStatement {

    }
}
