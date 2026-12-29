package com.dream.antlr.smt;

/**
 * 窗口函数 OVER 子句 AST。
 * 表示直接引用命名窗口，或包含 PARTITION BY、ORDER BY、窗口 frame 的完整定义。
 */
public class OverStatement extends Statement {
    private Statement windowName;
    private WindowSpecificationStatement specification;

    public Statement getWindowName() {
        return windowName;
    }

    public void setWindowName(Statement windowName) {
        this.windowName = windowName;
    }

    public WindowSpecificationStatement getSpecification() {
        return specification;
    }

    public void setSpecification(WindowSpecificationStatement specification) {
        this.specification = specification;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(windowName, specification);
    }

    @Override
    public OverStatement clone() {
        OverStatement overStatement = (OverStatement) super.clone();
        overStatement.setWindowName(clone(windowName));
        overStatement.setSpecification(
                specification == null ? null : specification.clone()
        );
        return overStatement;
    }
}
