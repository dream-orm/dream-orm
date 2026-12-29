package com.dream.antlr.smt;

/**
 * 运算符 AST 基类。
 * 通过优先级和具体子类描述算术、比较、逻辑、位运算、JSON 运算符及比较量词。
 */
public abstract class OperStatement extends Statement {
    private int level;

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return true;
    }

    @Override
    public OperStatement clone() {
        OperStatement operStatement = (OperStatement) super.clone();
        operStatement.setLevel(level);
        return operStatement;
    }

    /**
     * 加法运算符（+）AST。
     */
    public static class ADDStatement extends OperStatement {
        public ADDStatement() {
            setLevel(11);
        }
    }

    /**
     * 减法运算符（-）AST。
     */
    public static class SUBStatement extends OperStatement {
        public SUBStatement() {
            setLevel(11);
        }
    }

    /**
     * 小于比较运算符（<）AST。
     */
    public static class LTStatement extends OperStatement {
        public LTStatement() {
            setLevel(7);
        }
    }

    /**
     * 乘法运算符（*）AST。
     */
    public static class STARStatement extends OperStatement {
        public STARStatement() {
            setLevel(12);
        }
    }

    /**
     * 浮点除法运算符（/）AST。
     */
    public static class DIVIDEStatement extends OperStatement {
        public DIVIDEStatement() {
            setLevel(12);
        }
    }

    /**
     * MySQL DIV 整数除法运算符 AST，优先级与乘除类运算符一致。
     */
    public static class DIVStatement extends OperStatement {
        public DIVStatement() {
            setLevel(12);
        }
    }

    /**
     * 取模运算符（%）AST。
     */
    public static class MODStatement extends OperStatement {
        public MODStatement() {
            setLevel(12);
        }
    }

    /**
     * 左移位运算符（<<）AST。
     */
    public static class LLMStatement extends OperStatement {
        public LLMStatement() {
            setLevel(10);
        }
    }

    /**
     * 右移位运算符（>>）AST。
     */
    public static class RRMStatement extends OperStatement {
        public RRMStatement() {
            setLevel(10);
        }
    }

    /**
     * 逻辑与运算符（AND）AST。
     */
    public static class ANDStatement extends OperStatement {
        public ANDStatement() {
            setLevel(2);
        }
    }

    /**
     * 按位与运算符（&）AST。
     */
    public static class BITANDStatement extends OperStatement {
        public BITANDStatement() {
            setLevel(6);
        }
    }

    /**
     * 按位或运算符（|）AST。
     */
    public static class BITORStatement extends OperStatement {
        public BITORStatement() {
            setLevel(5);
        }
    }

    /**
     * 按位异或运算符（^）AST。
     */
    public static class BITXORStatement extends OperStatement {
        public BITXORStatement() {
            setLevel(4);
        }
    }

    /**
     * 逻辑或运算符（OR）AST。
     */
    public static class ORStatement extends OperStatement {
        public ORStatement() {
            setLevel(0);
        }
    }

    /**
     * 逻辑 XOR 运算符 AST。
     */
    public static class XORStatement extends OperStatement {
        public XORStatement() {
            setLevel(1);
        }
    }

    /**
     * 大于比较运算符（>）AST。
     */
    public static class GTStatement extends OperStatement {
        public GTStatement() {
            setLevel(7);
        }
    }

    /**
     * 小于等于比较运算符（<=）AST。
     */
    public static class LEQStatement extends OperStatement {
        public LEQStatement() {
            setLevel(7);
        }
    }

    /**
     * 大于等于比较运算符（>=）AST。
     */
    public static class GEQStatement extends OperStatement {
        public GEQStatement() {
            setLevel(7);
        }
    }

    /**
     * 相等比较运算符（=）AST。
     */
    public static class EQStatement extends OperStatement {
        public EQStatement() {
            setLevel(7);
        }
    }

    /**
     * MySQL NULL 安全相等运算符（<=>）AST。
     */
    public static class NullSafeEqStatement extends OperStatement {
        public NullSafeEqStatement() {
            setLevel(7);
        }
    }

    /**
     * 不等比较运算符（<>/!=）AST。
     */
    public static class NEQStatement extends OperStatement {
        public NEQStatement() {
            setLevel(7);
        }
    }

    /**
     * IS 判断运算符 AST。
     */
    public static class ISStatement extends OperStatement {
        public ISStatement() {
            setLevel(7);
        }
    }

    /**
     * IN 集合成员判断运算符 AST。
     */
    public static class INStatement extends OperStatement {
        public INStatement() {
            setLevel(7);
        }
    }

    /**
     * 逻辑非运算符（NOT）AST。
     */
    public static class NOTStatement extends OperStatement {
        public NOTStatement() {
            setLevel(3);
        }
    }

    /**
     * EXISTS 子查询判断运算符 AST。
     */
    public static class EXISTSStatement extends OperStatement {
        public EXISTSStatement() {
            setLevel(7);
        }
    }


    /**
     * LIKE 模式匹配运算符 AST，并保存可选 ESCAPE 字符表达式。
     */
    public static class LIKEStatement extends OperStatement {
        private Statement escape;

        public LIKEStatement() {
            setLevel(7);
        }

        public Statement getEscape() {
            return escape;
        }

        public void setEscape(Statement escape) {
            this.escape = escape;
        }

        @Override
        public LIKEStatement clone() {
            LIKEStatement likeStatement = (LIKEStatement) super.clone();
            likeStatement.setEscape(clone(escape));
            return likeStatement;
        }
    }

    /**
     * MySQL SOUNDS LIKE 语音相似比较运算符 AST。
     */
    public static class SoundsLikeStatement extends OperStatement {
        public SoundsLikeStatement() {
            setLevel(7);
        }
    }

    /**
     * MySQL MEMBER OF JSON 数组成员判断运算符 AST。
     */
    public static class MemberOfStatement extends OperStatement {
        public MemberOfStatement() {
            setLevel(7);
        }
    }

    /**
     * MySQL REGEXP/RLIKE 正则匹配运算符 AST。
     */
    public static class RegExpStatement extends OperStatement {
        public RegExpStatement() {
            setLevel(7);
        }
    }

    /**
     * MySQL JSON 路径提取运算符（->）AST。
     */
    public static class JsonExtractOperatorStatement extends OperStatement {
        public JsonExtractOperatorStatement() {
            setLevel(13);
        }
    }

    /**
     * MySQL JSON 提取并去引号运算符（->>）AST。
     */
    public static class JsonUnquoteOperatorStatement extends OperStatement {
        public JsonUnquoteOperatorStatement() {
            setLevel(13);
        }
    }

    /**
     * BETWEEN 范围比较运算符 AST。
     */
    public static class BETWEENStatement extends OperStatement {
        public BETWEENStatement() {
            setLevel(7);
        }
    }

    /**
     * 比较量词表达式，例如 {@code = ANY (SELECT ...)}。
     */
    public static class QuantifiedComparisonStatement extends OperStatement {
        private String comparison;
        private String quantifier;

        public QuantifiedComparisonStatement() {
            setLevel(7);
        }

        public QuantifiedComparisonStatement(
                String comparison,
                String quantifier
        ) {
            this();
            this.comparison = comparison;
            this.quantifier = quantifier;
        }

        public String getComparison() {
            return comparison;
        }

        public void setComparison(String comparison) {
            this.comparison = comparison;
        }

        public String getQuantifier() {
            return quantifier;
        }

        public void setQuantifier(String quantifier) {
            this.quantifier = quantifier;
        }

        @Override
        public QuantifiedComparisonStatement clone() {
            QuantifiedComparisonStatement statement =
                    (QuantifiedComparisonStatement) super.clone();
            statement.setComparison(comparison);
            statement.setQuantifier(quantifier);
            return statement;
        }
    }
}
