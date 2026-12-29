package com.dream.antlr.smt;

/**
 * CAST 目标类型节点基类。
 * 保存被转换表达式，并由具体子类区分字符、数值、日期时间和 JSON 等目标类型。
 */
public abstract class CastTypeStatement extends Statement {
    private Statement statement;

    public CastTypeStatement(Statement statement) {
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
    public Statement clone() {
        CastTypeStatement castTypeStatement = (CastTypeStatement) super.clone();
        castTypeStatement.setStatement(clone(statement));
        return castTypeStatement;
    }

    /**
     * CAST(... AS CHAR) 目标类型 AST。
     */
    public static class CharCastStatement extends CastTypeStatement {

        public CharCastStatement(Statement statement) {
            super(statement);
        }
    }

    /**
     * CAST(... AS DATE) 目标类型 AST。
     */
    public static class DateCastStatement extends CastTypeStatement {

        public DateCastStatement(Statement statement) {
            super(statement);
        }
    }

    /**
     * CAST(... AS TIME) 目标类型 AST。
     */
    public static class TimeCastStatement extends CastTypeStatement {

        public TimeCastStatement(Statement statement) {
            super(statement);
        }
    }

    /**
     * CAST(... AS DATETIME) 目标类型 AST。
     */
    public static class DateTimeCastStatement extends CastTypeStatement {

        public DateTimeCastStatement(Statement statement) {
            super(statement);
        }
    }

    /**
     * CAST(... AS SIGNED) 目标类型 AST。
     */
    public static class SignedCastStatement extends CastTypeStatement {

        public SignedCastStatement(Statement statement) {
            super(statement);
        }
    }

    /**
     * CAST(... AS UNSIGNED) 目标类型 AST。
     */
    public static class UnSignedCastStatement extends CastTypeStatement {

        public UnSignedCastStatement(Statement statement) {
            super(statement);
        }
    }

    /**
     * CAST(... AS FLOAT) 目标类型 AST。
     */
    public static class FloatCastStatement extends CastTypeStatement {

        public FloatCastStatement(Statement statement) {
            super(statement);
        }
    }

    /**
     * CAST(... AS DOUBLE) 目标类型 AST。
     */
    public static class DoubleCastStatement extends CastTypeStatement {

        public DoubleCastStatement(Statement statement) {
            super(statement);
        }
    }

    /**
     * CAST(... AS DECIMAL) 目标类型 AST，并保存可选精度参数。
     */
    public static class DecimalCastStatement extends CastTypeStatement {
        public Statement paramStatement;

        public DecimalCastStatement(Statement statement) {
            super(statement);
        }

        public Statement getParamStatement() {
            return paramStatement;
        }

        public void setParamStatement(Statement paramStatement) {
            this.paramStatement = paramStatement;
        }
    }

    /**
     * CAST(expr AS JSON) 目标类型 AST。
     */
    public static class JsonCastStatement extends CastTypeStatement {

        public JsonCastStatement(Statement statement) {
            super(statement);
        }
    }

}
