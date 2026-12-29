package com.dream.antlr.config;

/**
 * 词法表达式的识别结果。
 * 记录表达式类型、原始文本及其在输入 SQL 中的起止位置，供递归下降解析器决定下一段语法分支。
 */
public class ExprInfo {

    private final String info;
    private final int start;
    private final int end;
    private ExprType exprType;

    public ExprInfo(ExprType exprType, String info) {
        this(exprType, info, 0, 0);
    }

    public ExprInfo(ExprType exprType, String info, int start, int end) {
        this.exprType = exprType;
        this.info = info;
        this.start = start;
        this.end = end;
    }

    public ExprType getExprType() {
        return exprType;
    }

    public void setExprType(ExprType exprType) {
        this.exprType = exprType;
    }

    public int getStart() {
        return start;
    }

    public int getEnd() {
        return end;
    }

    public String getInfo() {
        return info;
    }
}
