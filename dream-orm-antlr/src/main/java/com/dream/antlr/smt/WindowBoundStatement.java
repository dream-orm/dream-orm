package com.dream.antlr.smt;

/**
 * 窗口 frame 的边界，例如 CURRENT ROW、6 PRECEDING。
 */
public class WindowBoundStatement extends Statement {
    private BoundType type;
    private Statement offset;

    public BoundType getType() {
        return type;
    }

    public void setType(BoundType type) {
        this.type = type;
    }

    public Statement getOffset() {
        return offset;
    }

    public void setOffset(Statement offset) {
        this.offset = offset;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(offset);
    }

    @Override
    public WindowBoundStatement clone() {
        WindowBoundStatement windowBoundStatement = (WindowBoundStatement) super.clone();
        windowBoundStatement.setType(type);
        windowBoundStatement.setOffset(clone(offset));
        return windowBoundStatement;
    }

    /**
     * 窗口 frame 边界类型。
     * 覆盖起始/结束无界、当前行以及前后 N 行等标准边界。
     */
    public enum BoundType {
        UNBOUNDED_PRECEDING,
        PRECEDING,
        CURRENT_ROW,
        FOLLOWING,
        UNBOUNDED_FOLLOWING
    }
}
