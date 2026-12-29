package com.dream.antlr.smt;

/**
 * SELECT 锁定子句 AST。
 * 表示 FOR UPDATE、FOR SHARE、OF 表列表以及 NOWAIT/SKIP LOCKED 等可选行为。
 */
public class ForUpdateStatement extends Statement {
    private boolean share;
    private boolean noWait;
    private boolean skipLocked;
    private Statement ofList;

    public boolean isShare() {
        return share;
    }

    public void setShare(boolean share) {
        this.share = share;
    }

    public boolean isNoWait() {
        return noWait;
    }

    public void setNoWait(boolean noWait) {
        this.noWait = noWait;
    }

    public boolean isSkipLocked() {
        return skipLocked;
    }

    public void setSkipLocked(boolean skipLocked) {
        this.skipLocked = skipLocked;
    }

    public Statement getOfList() {
        return ofList;
    }

    public void setOfList(Statement ofList) {
        this.ofList = ofList;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(ofList);
    }

    @Override
    public ForUpdateStatement clone() {
        ForUpdateStatement forUpdateStatement = (ForUpdateStatement) super.clone();
        forUpdateStatement.setShare(share);
        forUpdateStatement.setNoWait(noWait);
        forUpdateStatement.setSkipLocked(skipLocked);
        forUpdateStatement.setOfList(clone(ofList));
        return forUpdateStatement;
    }
}
