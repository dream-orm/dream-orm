package com.dream.tdengine.statement;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.MyFunctionStatement;
import com.dream.antlr.sql.ToSQL;

import java.util.List;

/**
 * TDengine 窗口表达式 AST 基类。
 * 统一承载 SESSION、STATE_WINDOW 和 INTERVAL+SLIDING+FILL 三类时序窗口，并按各自语法渲染。
 */
public abstract class TdWindowStatement extends MyFunctionStatement {
    /**
     * 以相邻记录时间间隔划分会话的 {@code SESSION(...)} 窗口。
     */
    public static class TdSessionWindowStatement extends TdWindowStatement {

        @Override
        public String toString(ToSQL toSQL, Assist assist, List<Invoker> invokerList) throws AntlrException {
            return " SESSION(" + toSQL.toStr(paramsStatement, assist, invokerList) + ")";
        }
    }

    /**
     * 按状态列取值变化划分区间的 {@code STATE_WINDOW(...)} 窗口。
     */
    public static class TdStateWindowStatement extends TdWindowStatement {

        @Override
        public String toString(ToSQL toSQL, Assist assist, List<Invoker> invokerList) throws AntlrException {
            return " STATE_WINDOW(" + toSQL.toStr(paramsStatement, assist, invokerList) + ")";
        }
    }

    /**
     * 固定时间间隔窗口，按顺序组合 INTERVAL、SLIDING 和 FILL 子句。
     */
    public static class TdIntervalWindowStatement extends TdWindowStatement {
        private TdIntervalStatement interval;
        private TdSlidingStatement sliding;
        private TdFillStatement fill;

        public TdIntervalStatement getInterval() {
            return interval;
        }

        public void setInterval(TdIntervalStatement interval) {
            this.interval = interval;
        }

        public TdSlidingStatement getSliding() {
            return sliding;
        }

        public void setSliding(TdSlidingStatement sliding) {
            this.sliding = sliding;
        }

        public TdFillStatement getFill() {
            return fill;
        }

        public void setFill(TdFillStatement fill) {
            this.fill = fill;
        }

        @Override
        public String toString(ToSQL toSQL, Assist assist, List<Invoker> invokerList) throws AntlrException {
            return toSQL.toStr(interval, assist, invokerList) + toSQL.toStr(sliding, assist, invokerList) + toSQL.toStr(fill, assist, invokerList);
        }

        @Override
        public TdIntervalWindowStatement clone() {
            TdIntervalWindowStatement tdIntervalWindowStatement = (TdIntervalWindowStatement) super.clone();
            tdIntervalWindowStatement.setInterval((TdIntervalStatement) clone(interval));
            tdIntervalWindowStatement.setSliding((TdSlidingStatement) clone(sliding));
            tdIntervalWindowStatement.setFill((TdFillStatement) clone(fill));
            return tdIntervalWindowStatement;
        }
    }
}
