package com.dream.antlr.smt;

/**
 * MySQL optimizer hint 或版本化注释。
 */
public class HintStatement extends Statement {
    private String value;

    public HintStatement(String value) {
        this.value = value;
    }

    public String getValue() {
        return value;
    }

    public void setValue(String value) {
        this.value = value;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return true;
    }

    @Override
    public HintStatement clone() {
        HintStatement hintStatement = (HintStatement) super.clone();
        hintStatement.setValue(value);
        return hintStatement;
    }
}
