package com.dream.antlr.smt;

/**
 * 通用分页子句 AST。
 * 保存两个分页参数及 offset 语义开关，由各数据库方言决定渲染为 LIMIT/OFFSET 或 OFFSET/FETCH。
 */
public class LimitStatement extends Statement {
    private Statement first;
    private Statement second;
    private boolean offset;

    public Statement getFirst() {
        return first;
    }

    public void setFirst(Statement first) {
        this.first = first;
    }

    public Statement getSecond() {
        return second;
    }

    public void setSecond(Statement second) {
        this.second = second;
    }

    public boolean isOffset() {
        return offset;
    }

    public void setOffset(boolean offset) {
        this.offset = offset;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(first, second);
    }

    @Override
    public LimitStatement clone() {
        LimitStatement limitStatement = (LimitStatement) super.clone();
        limitStatement.setFirst(clone(first));
        limitStatement.setSecond(clone(second));
        limitStatement.setOffset(offset);
        return limitStatement;
    }
}
