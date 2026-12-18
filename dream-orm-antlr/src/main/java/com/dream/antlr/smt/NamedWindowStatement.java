package com.dream.antlr.smt;

/**
 * WINDOW name AS (window_specification)。
 */
public class NamedWindowStatement extends Statement {
    private Statement name;
    private WindowSpecificationStatement specification;

    public Statement getName() {
        return name;
    }

    public void setName(Statement name) {
        this.name = name;
    }

    public WindowSpecificationStatement getSpecification() {
        return specification;
    }

    public void setSpecification(WindowSpecificationStatement specification) {
        this.specification = specification;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(name, specification);
    }

    @Override
    public NamedWindowStatement clone() {
        NamedWindowStatement namedWindowStatement =
                (NamedWindowStatement) super.clone();
        namedWindowStatement.setName(clone(name));
        namedWindowStatement.setSpecification(
                specification == null ? null : specification.clone()
        );
        return namedWindowStatement;
    }
}
