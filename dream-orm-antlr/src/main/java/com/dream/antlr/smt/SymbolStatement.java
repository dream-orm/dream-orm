package com.dream.antlr.smt;


/**
 * 标量 SQL 符号 AST 基类。
 * 直接保存原始符号文本并支持克隆，具体子类分别表达标识符、数字、占位符和字符串字面量。
 */
public abstract class SymbolStatement extends Statement {
    protected String symbol;

    public SymbolStatement(String symbol) {
        setSymbol(symbol);
    }

    @Override
    public int getNameId() {
        return SymbolStatement.class.getSimpleName().hashCode();
    }

    public String getSymbol() {
        return symbol;
    }

    public void setSymbol(String symbol) {
        this.symbol = symbol;
    }

    public String getValue() {
        return symbol;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return true;
    }

    @Override
    public SymbolStatement clone() {
        SymbolStatement symbolStatement = (SymbolStatement) super.clone();
        symbolStatement.setSymbol(symbol);
        return symbolStatement;
    }

    /**
     * 普通标识符或关键字片段，按原文本参与 SQL 渲染。
     */
    public static class LetterStatement extends SymbolStatement {
        public LetterStatement(String symbol) {
            super(symbol);
        }
    }

    /**
     * 数值字面量节点。
     */
    public static class NumberStatement extends SymbolStatement {
        public NumberStatement(String symbol) {
            super(symbol);
        }
    }

    /**
     * JDBC 预编译占位符 {@code ?} 节点。
     */
    public static class MarkStatement extends SymbolStatement {
        public MarkStatement() {
            super("?");
        }
    }

    /**
     * 单引号字符串字面量节点。
     */
    public static class StrStatement extends SymbolStatement {

        public StrStatement(String symbol) {
            super(symbol);
        }

        @Override
        public String getSymbol() {
            return "'" + getValue() + "'";
        }
    }

    /**
     * 双引号字符串字面量节点，用于需要区分 Java/双引号文本的语法场景。
     */
    public static class JavaStrStatement extends SymbolStatement {
        public JavaStrStatement(String symbol) {
            super(symbol);
        }

        @Override
        public String getSymbol() {
            return "\"" + getValue() + "\"";
        }
    }

    /**
     * 反引号标识符节点，用于需要引用数据库保留字或特殊列名的场景。
     */
    public static class SingleMarkStatement extends SymbolStatement {
        public SingleMarkStatement(String symbol) {
            super(symbol);
        }

        @Override
        public int getNameId() {
            return SingleMarkStatement.class.getSimpleName().hashCode();
        }

        @Override
        public String getSymbol() {
            return "`" + getValue() + "`";
        }
    }
}
