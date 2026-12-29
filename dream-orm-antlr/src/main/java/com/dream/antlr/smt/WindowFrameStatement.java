package com.dream.antlr.smt;

/**
 * SQL 窗口函数的 frame 子句。
 */
public class WindowFrameStatement extends Statement {
    private Unit unit;
    private WindowBoundStatement start;
    private WindowBoundStatement end;

    public Unit getUnit() {
        return unit;
    }

    public void setUnit(Unit unit) {
        this.unit = unit;
    }

    public WindowBoundStatement getStart() {
        return start;
    }

    public void setStart(WindowBoundStatement start) {
        this.start = start;
    }

    public WindowBoundStatement getEnd() {
        return end;
    }

    public void setEnd(WindowBoundStatement end) {
        this.end = end;
    }

    public boolean isBetween() {
        return end != null;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(start, end);
    }

    @Override
    public WindowFrameStatement clone() {
        WindowFrameStatement windowFrameStatement = (WindowFrameStatement) super.clone();
        windowFrameStatement.setUnit(unit);
        windowFrameStatement.setStart((WindowBoundStatement) clone(start));
        windowFrameStatement.setEnd((WindowBoundStatement) clone(end));
        return windowFrameStatement;
    }

    /**
     * 窗口 frame 计数单位：行、值范围或同行组。
     */
    public enum Unit {
        ROWS,
        RANGE,
        GROUPS
    }
}
