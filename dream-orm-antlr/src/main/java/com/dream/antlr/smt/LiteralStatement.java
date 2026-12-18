package com.dream.antlr.smt;

/**
 * MySQL 专用字面量，例如 X'FF'、b'1010'、0xFF、_utf8mb4'text'。
 */
public class LiteralStatement extends Statement {
    private String value;

    public LiteralStatement(String value) {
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
    public LiteralStatement clone() {
        LiteralStatement literalStatement = (LiteralStatement) super.clone();
        literalStatement.setValue(value);
        return literalStatement;
    }
}
