package com.dream.antlr.smt;

/**
 * SQL INTERVAL 表达式 AST 基类。
 * 标准子类区分年、月、日等时间单位，MySQL 组合单位由内部子类保留原始单位文本。
 */
public abstract class IntervalStatement extends Statement {
    private Statement statement;

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(statement);
    }

    public Statement getStatement() {
        return statement;
    }

    public void setStatement(Statement statement) {
        this.statement = statement;
    }

    @Override
    public IntervalStatement clone() {
        IntervalStatement intervalStatement = (IntervalStatement) super.clone();
        intervalStatement.setStatement(clone(statement));
        return intervalStatement;
    }

    /**
     * 年间隔 AST。
     */
    public static class YearIntervalStatement extends IntervalStatement {
    }

    /**
     * 季度间隔 AST。
     */
    public static class QuarterIntervalStatement extends IntervalStatement {
    }

    /**
     * 月间隔 AST。
     */
    public static class MonthIntervalStatement extends IntervalStatement {
    }

    /**
     * 周间隔 AST。
     */
    public static class WeekIntervalStatement extends IntervalStatement {
    }

    /**
     * 日间隔 AST。
     */
    public static class DayIntervalStatement extends IntervalStatement {
    }

    /**
     * 小时间隔 AST。
     */
    public static class HourIntervalStatement extends IntervalStatement {
    }

    /**
     * 分钟间隔 AST。
     */
    public static class MinuteIntervalStatement extends IntervalStatement {
    }

    /**
     * 秒间隔 AST。
     */
    public static class SecondIntervalStatement extends IntervalStatement {
    }

    /**
     * MySQL 组合或微秒 INTERVAL 单位 AST。
     * 保留 DAY_HOUR、SECOND_MICROSECOND 等原始单位名称。
     */
    public static class MysqlIntervalStatement extends IntervalStatement {
        private String unit;

        public MysqlIntervalStatement(String unit) {
            this.unit = unit;
        }

        public String getUnit() {
            return unit;
        }

        public void setUnit(String unit) {
            this.unit = unit;
        }

        @Override
        public MysqlIntervalStatement clone() {
            MysqlIntervalStatement mysqlIntervalStatement =
                    (MysqlIntervalStatement) super.clone();
            mysqlIntervalStatement.setUnit(unit);
            return mysqlIntervalStatement;
        }
    }
}
