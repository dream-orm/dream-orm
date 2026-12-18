package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.BraceStatement;
import com.dream.antlr.smt.ConditionStatement;
import com.dream.antlr.smt.OperStatement;
import com.dream.antlr.smt.Statement;

import java.util.Locale;

/**
 * 比较表达式与条件语法解析器。
 * 解析比较运算、ANY/SOME/ALL 量词、LIKE/ESCAPE、REGEXP、BETWEEN 以及 AND/XOR/OR 条件组合。
 */
public class CompareExpr extends TreeExpr {
    public static final ExprType[] COMPARE = {ExprType.LT, ExprType.GT, ExprType.LEQ, ExprType.NEQ, ExprType.EQ, ExprType.NULL_SAFE_EQ, ExprType.GEQ, ExprType.IS, ExprType.IN, ExprType.NOT, ExprType.EXISTS, ExprType.LIKE, ExprType.REGEXP, ExprType.BETWEEN, ExprType.SOUNDS, ExprType.MEMBER};
    public static final ExprType[] CONDITION = {ExprType.AND, ExprType.XOR, ExprType.OR};
    private OperStatement.LIKEStatement likeStatement;

    public CompareExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        this(exprReader, () -> new OperExpr(exprReader, myFunctionFactory), myFunctionFactory);
    }

    public CompareExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
        super(exprReader, helper, myFunctionFactory);
        setExprTypes(ExprType.NOT, ExprType.EXISTS, ExprType.HELP, ExprType.LBRACE);
    }

    @Override
    public Statement nil() {
        if (top.getOper() != null) {
            return top;
        } else {
            return top.getLeft();
        }

    }

    @Override
    protected Statement exprAnd(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.ANDStatement());
        this.setExprTypes(ExprType.NOT, ExprType.EXISTS, ExprType.HELP, ExprType.LBRACE);
        return expr();
    }

    @Override
    protected Statement exprOr(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.ORStatement());
        this.setExprTypes(ExprType.NOT, ExprType.EXISTS, ExprType.HELP, ExprType.LBRACE);
        return expr();
    }

    @Override
    protected Statement exprXor(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.XORStatement());
        this.setExprTypes(ExprType.NOT, ExprType.EXISTS, ExprType.HELP, ExprType.LBRACE);
        return expr();
    }

    @Override
    protected Statement exprLt(ExprInfo exprInfo) throws AntlrException {
        return exprComparison("<", new OperStatement.LTStatement());
    }

    @Override
    protected Statement exprLeq(ExprInfo exprInfo) throws AntlrException {
        return exprComparison("<=", new OperStatement.LEQStatement());
    }

    @Override
    protected Statement exprGt(ExprInfo exprInfo) throws AntlrException {
        return exprComparison(">", new OperStatement.GTStatement());
    }

    @Override
    protected Statement exprGeq(ExprInfo exprInfo) throws AntlrException {
        return exprComparison(">=", new OperStatement.GEQStatement());
    }

    @Override
    protected Statement exprEq(ExprInfo exprInfo) throws AntlrException {
        return exprComparison("=", new OperStatement.EQStatement());
    }

    @Override
    protected Statement exprNullSafeEq(ExprInfo exprInfo) throws AntlrException {
        return exprComparison(
                "<=>",
                new OperStatement.NullSafeEqStatement()
        );
    }

    @Override
    protected Statement exprNeq(ExprInfo exprInfo) throws AntlrException {
        return exprComparison("<>", new OperStatement.NEQStatement());
    }

    private Statement exprComparison(
            String comparison,
            OperStatement operation
    ) throws AntlrException {
        push();
        ExprInfo quantifier = exprReader.getLastInfo();
        // MySQL 在比较运算符后允许 ANY/SOME/ALL，此时右侧必须是括号包围的子查询。
        if (isQuantifier(quantifier)) {
            String quantifierName =
                    quantifier.getInfo().toUpperCase(Locale.ROOT);
            push();
            exprTree(
                    new OperStatement.QuantifiedComparisonStatement(
                            comparison,
                            quantifierName
                    )
            );
            setExprTypes(ExprType.LBRACE);
        } else {
            exprTree(operation);
            setExprTypes(ExprType.LBRACE, ExprType.HELP);
        }
        return expr();
    }

    private boolean isQuantifier(ExprInfo exprInfo) {
        if (exprInfo == null) {
            return false;
        }
        if (exprInfo.getExprType() == ExprType.ALL) {
            return true;
        }
        String word = exprInfo.getInfo();
        return "ANY".equalsIgnoreCase(word)
                || "SOME".equalsIgnoreCase(word);
    }

    @Override
    protected Statement exprLike(ExprInfo exprInfo) throws AntlrException {
        push();
        likeStatement = new OperStatement.LIKEStatement();
        exprTree(likeStatement);
        setExprTypes(ExprType.LBRACE, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprRegExp(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.RegExpStatement());
        setExprTypes(ExprType.LBRACE, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprBetween(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.BETWEENStatement());
        BetweenAndExpr betweenAndExpr = new BetweenAndExpr(exprReader, myFunctionFactory);
        exprTree(betweenAndExpr.expr());
        setExprTypes(ExprType.AND, ExprType.OR, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprIs(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.ISStatement());
        setExprTypes(ExprType.NOT, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprIn(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.INStatement());
        setExprTypes(ExprType.LBRACE);
        return expr();
    }

    @Override
    protected Statement exprNot(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.NOTStatement());
        setExprTypes(
                ExprType.NOT,
                ExprType.IN,
                ExprType.LIKE,
                ExprType.IS,
                ExprType.EXISTS,
                ExprType.BETWEEN,
                ExprType.REGEXP,
                ExprType.SOUNDS,
                ExprType.MEMBER,
                ExprType.HELP
        );
        return expr();
    }

    @Override
    protected Statement exprEscape(ExprInfo exprInfo) throws AntlrException {
        // ESCAPE 只属于前一个 LIKE 表达式，不能作为独立条件运算符解析。
        if (likeStatement == null) {
            throw new AntlrException("SQL语法错误：ESCAPE只能用于LIKE表达式");
        }
        push();
        likeStatement.setEscape(
                new OperExpr(exprReader, myFunctionFactory).expr()
        );
        setExprTypes(COMPARE).addExprTypes(CONDITION)
                .addExprTypes(OperExpr.OPER)
                .addExprTypes(ExprType.ESCAPE)
                .addExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprSounds(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo like = exprReader.getLastInfo();
        if (like == null || like.getExprType() != ExprType.LIKE) {
            throw new AntlrException("SQL语法错误：SOUNDS之后需要LIKE");
        }
        push();
        exprTree(new OperStatement.SoundsLikeStatement());
        setExprTypes(ExprType.LBRACE, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprMember(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo of = exprReader.getLastInfo();
        if (of == null || !"OF".equalsIgnoreCase(of.getInfo())) {
            throw new AntlrException("SQL语法错误：MEMBER之后需要OF");
        }
        push();
        exprTree(new OperStatement.MemberOfStatement());
        setExprTypes(ExprType.LBRACE);
        return expr();
    }

    @Override
    protected Statement exprExists(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.EXISTSStatement());
        setExprTypes(ExprType.LBRACE);
        return expr();
    }

    @Override
    protected Statement exprLBrace(ExprInfo exprInfo) throws AntlrException {
        BraceExpr braceExpr = new BraceExpr(exprReader, myFunctionFactory);
        BraceStatement braceStatement = (BraceStatement) braceExpr.expr();
        exprTree(braceStatement);
        setExprTypes(COMPARE).addExprTypes(CONDITION)
                .addExprTypes(OperExpr.OPER)
                .addExprTypes(ExprType.ESCAPE)
                .addExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprSelf(ExprInfo exprInfo) throws AntlrException {
        OperExpr operExpr = new OperExpr(exprReader, this, myFunctionFactory);
        operExpr.setExprTypes(OperExpr.OPER);
        operExpr.expr();
        setExprTypes(COMPARE).addExprTypes(CONDITION)
                .addExprTypes(ExprType.ESCAPE)
                .addExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprHelp(Statement statement) throws AntlrException {
        exprTree(statement);
        setExprTypes(COMPARE).addExprTypes(CONDITION)
                .addExprTypes(ExprType.ESCAPE)
                .addExprTypes(ExprType.NIL);
        return expr();
    }

    /**
     * BETWEEN 低值与高值子表达式解析器。
     */
    public static class BetweenAndExpr extends HelperExpr {
        private final ConditionStatement bet = new ConditionStatement();

        public BetweenAndExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
            this(exprReader, () -> new OperExpr(exprReader, myFunctionFactory), myFunctionFactory);
        }

        public BetweenAndExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
            super(exprReader, helper, myFunctionFactory);
        }

        @Override
        protected Statement exprHelp(Statement statement) throws AntlrException {
            if (bet.getLeft() == null) {
                bet.setLeft(statement);
                setExprTypes(ExprType.AND);
            } else {
                bet.setRight(statement);
                setExprTypes(ExprType.NIL);
            }
            return expr();
        }

        @Override
        protected Statement exprAnd(ExprInfo exprInfo) throws AntlrException {
            push();
            bet.setOper(new OperStatement.ANDStatement());
            setExprTypes(ExprType.HELP);
            return expr();
        }

        @Override
        public Statement nil() {
            return bet;
        }
    }
}
