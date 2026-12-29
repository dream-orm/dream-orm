package com.dream.antlr.smt;

/**
 * SELECT 的 WINDOW 子句。
 */
public class WindowStatement extends Statement {
    private Statement windowList;

    public Statement getWindowList() {
        return windowList;
    }

    public void setWindowList(Statement windowList) {
        this.windowList = windowList;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(windowList);
    }

    @Override
    public WindowStatement clone() {
        WindowStatement windowStatement = (WindowStatement) super.clone();
        windowStatement.setWindowList(clone(windowList));
        return windowStatement;
    }
}
