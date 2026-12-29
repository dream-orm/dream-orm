package com.dream.antlr.smt;

/**
 * CONVERT 目标类型节点基类。
 * 覆盖数值、字符、日期时间转换以及 CONVERT(expr USING charset) 形式。
 */
public abstract class ConvertTypeStatement extends Statement {
    private Statement statement;

    public ConvertTypeStatement(Statement statement) {
        setStatement(statement);
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(statement);
    }

    public Statement getStatement() {
        return statement;
    }

    public void setStatement(Statement statement) {
        this.statement = statement;
    }

    @Override
    public ConvertTypeStatement clone() {
        ConvertTypeStatement convertTypeStatement = (ConvertTypeStatement) super.clone();
        convertTypeStatement.setStatement(clone(statement));
        return convertTypeStatement;
    }

    /**
     * CONVERT(expr, CHAR) 目标类型 AST。
     */
    public static class CharConvertStatement extends ConvertTypeStatement {

        public CharConvertStatement(Statement statement) {
            super(statement);
        }
    }

    /**
     * CONVERT(expr, DATE) 目标类型 AST。
     */
    public static class DateConvertStatement extends ConvertTypeStatement {

        public DateConvertStatement(Statement statement) {
            super(statement);
        }
    }

    /**
     * CONVERT(expr, TIME) 目标类型 AST。
     */
    public static class TimeConvertStatement extends ConvertTypeStatement {

        public TimeConvertStatement(Statement statement) {
            super(statement);
        }
    }

    /**
     * CONVERT(expr, DATETIME) 目标类型 AST。
     */
    public static class DateTimeConvertStatement extends ConvertTypeStatement {

        public DateTimeConvertStatement(Statement statement) {
            super(statement);
        }
    }

    /**
     * CONVERT(expr, SIGNED) 目标类型 AST。
     */
    public static class SignedConvertStatement extends ConvertTypeStatement {

        public SignedConvertStatement(Statement statement) {
            super(statement);
        }
    }

    /**
     * CONVERT(expr, UNSIGNED) 目标类型 AST。
     */
    public static class UnSignedConvertStatement extends ConvertTypeStatement {

        public UnSignedConvertStatement(Statement statement) {
            super(statement);
        }
    }

    /**
     * CONVERT(expr, FLOAT) 目标类型 AST。
     */
    public static class FloatConvertStatement extends ConvertTypeStatement {

        public FloatConvertStatement(Statement statement) {
            super(statement);
        }
    }

    /**
     * CONVERT(expr, DOUBLE) 目标类型 AST。
     */
    public static class DoubleConvertStatement extends ConvertTypeStatement {

        public DoubleConvertStatement(Statement statement) {
            super(statement);
        }
    }

    /**
     * CONVERT(expr, DECIMAL) 目标类型 AST，并保存可选精度参数。
     */
    public static class DecimalConvertStatement extends ConvertTypeStatement {
        public Statement paramStatement;

        public DecimalConvertStatement(Statement statement) {
            super(statement);
        }

        public Statement getParamStatement() {
            return paramStatement;
        }

        public void setParamStatement(Statement paramStatement) {
            this.paramStatement = paramStatement;
        }

        @Override
        public DecimalConvertStatement clone() {
            DecimalConvertStatement decimalConvertStatement = (DecimalConvertStatement) super.clone();
            decimalConvertStatement.setParamStatement(clone(paramStatement));
            return decimalConvertStatement;
        }
    }

    /**
     * MySQL CONVERT(expr USING charset) 表达式 AST。
     * 保存待转换表达式及目标字符集名称。
     */
    public static class UsingConvertStatement extends ConvertTypeStatement {
        private String characterSet;

        public UsingConvertStatement(Statement statement, String characterSet) {
            super(statement);
            this.characterSet = characterSet;
        }

        public String getCharacterSet() {
            return characterSet;
        }

        public void setCharacterSet(String characterSet) {
            this.characterSet = characterSet;
        }

        @Override
        public UsingConvertStatement clone() {
            UsingConvertStatement usingConvertStatement =
                    (UsingConvertStatement) super.clone();
            usingConvertStatement.setCharacterSet(characterSet);
            return usingConvertStatement;
        }
    }

}
