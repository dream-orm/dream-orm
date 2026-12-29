package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.BraceStatement;
import com.dream.antlr.smt.OperStatement;
import com.dream.antlr.smt.Statement;

/**
 * 运算符优先级解析器。
 * 按优先级解析算术、取模、位运算、DIV 和 JSON 路径提取运算符。
 */
public class OperExpr extends TreeExpr {
    public static final ExprType[] OPER = {
            ExprType.ADD,
            ExprType.SUB,
            ExprType.STAR,
            ExprType.DIVIDE,
            ExprType.DIV,
            ExprType.MOD,
            ExprType.LLM,
            ExprType.RRM,
            ExprType.BITAND,
            ExprType.BITOR,
            ExprType.BITXOR,
            ExprType.JSON_ARROW,
            ExprType.JSON_UNQUOTE_ARROW
    };
    private CompareExpr compareExpr;

    public OperExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        this(exprReader, () -> new ColumnExpr(exprReader, myFunctionFactory), myFunctionFactory);
    }

    public OperExpr(ExprReader exprReader, CompareExpr compareExpr, MyFunctionFactory myFunctionFactory) {
        this(exprReader, myFunctionFactory);
        this.compareExpr = compareExpr;
    }

    public OperExpr(ExprReader exprReader, Helper helper, MyFunctionFactory myFunctionFactory) {
        super(exprReader, helper, myFunctionFactory);
        setExprTypes(ExprType.ADD, ExprType.SUB, ExprType.HELP, ExprType.LBRACE);
    }

    @Override
    protected Statement exprAdd(ExprInfo exprInfo) throws AntlrException {
        push();
        OperStatement.ADDStatement addStatement = new OperStatement.ADDStatement();
        boolean positiveSign = (cur.getOper() != null && cur.getRight() == null) || cur.getLeft() == null;
        if (positiveSign) {
            addStatement.setLevel(13);
        }
        exprTree(addStatement);
        setExprTypes(ExprType.SUB, ExprType.LBRACE, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprSub(ExprInfo exprInfo) throws AntlrException {
        push();
        OperStatement.SUBStatement subStatement = new OperStatement.SUBStatement();
        boolean negativeSign = (cur.getOper() != null && cur.getRight() == null) || cur.getLeft() == null;
        if (negativeSign) {
            subStatement.setLevel(13);
        }
        exprTree(subStatement);
        setExprTypes(ExprType.LBRACE, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprStar(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.STARStatement());
        setExprTypes(ExprType.SUB, ExprType.LBRACE, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprLlm(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.LLMStatement());
        setExprTypes(ExprType.SUB, ExprType.LBRACE, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprRrm(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.RRMStatement());
        setExprTypes(ExprType.SUB, ExprType.LBRACE, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprDivide(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.DIVIDEStatement());
        setExprTypes(ExprType.SUB, ExprType.LBRACE, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprDiv(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.DIVStatement());
        setExprTypes(
                ExprType.SUB,
                ExprType.JSON_ARROW,
                ExprType.JSON_UNQUOTE_ARROW,
                ExprType.LBRACE,
                ExprType.HELP
        );
        return expr();
    }

    @Override
    protected Statement exprMod(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.MODStatement());
        setExprTypes(ExprType.LBRACE, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprJsonArrow(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.JsonExtractOperatorStatement());
        setExprTypes(
                ExprType.SUB,
                ExprType.JSON_ARROW,
                ExprType.JSON_UNQUOTE_ARROW,
                ExprType.LBRACE,
                ExprType.HELP
        );
        return expr();
    }

    @Override
    protected Statement exprJsonUnquoteArrow(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.JsonUnquoteOperatorStatement());
        setExprTypes(
                ExprType.SUB,
                ExprType.JSON_ARROW,
                ExprType.JSON_UNQUOTE_ARROW,
                ExprType.LBRACE,
                ExprType.HELP
        );
        return expr();
    }

    @Override
    protected Statement exprAnd(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.ANDStatement());
        this.setExprTypes(ExprType.HELP, ExprType.LBRACE);
        return expr();
    }

    @Override
    protected Statement exprBitAnd(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.BITANDStatement());
        this.setExprTypes(ExprType.HELP, ExprType.LBRACE);
        return expr();
    }

    @Override
    protected Statement exprBitOr(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.BITORStatement());
        this.setExprTypes(ExprType.HELP, ExprType.LBRACE);
        return expr();
    }

    @Override
    protected Statement exprBitXor(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.BITXORStatement());
        this.setExprTypes(ExprType.HELP, ExprType.LBRACE);
        return expr();
    }

    @Override
    protected Statement exprOr(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.ORStatement());
        this.setExprTypes(ExprType.HELP, ExprType.LBRACE);
        return expr();
    }

    @Override
    protected Statement exprLt(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.LTStatement());
        setExprTypes(ExprType.LBRACE, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprLeq(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.LEQStatement());
        setExprTypes(ExprType.LBRACE, ExprType.HELP);
        return expr();

    }

    @Override
    protected Statement exprGt(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.GTStatement());
        setExprTypes(ExprType.LBRACE, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprGeq(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.GEQStatement());
        setExprTypes(ExprType.LBRACE, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprEq(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.EQStatement());
        setExprTypes(ExprType.LBRACE, ExprType.HELP);
        return expr();
    }

    @Override
    protected Statement exprNeq(ExprInfo exprInfo) throws AntlrException {
        push();
        exprTree(new OperStatement.NEQStatement());
        setExprTypes(ExprType.LBRACE, ExprType.HELP);
        return expr();
    }


    @Override
    protected Statement exprLBrace(ExprInfo exprInfo) throws AntlrException {
        BraceExpr braceExpr = new BraceExpr(exprReader, myFunctionFactory);
        BraceStatement braceStatement = (BraceStatement) braceExpr.expr();
        exprTree(braceStatement);
        setExprTypes(OPER).addExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprHelp(Statement statement) throws AntlrException {
        exprTree(statement);
        setExprTypes(OPER).addExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected void exprTree(OperStatement oper) {
        if (compareExpr == null) {
            super.exprTree(oper);
        } else {
            compareExpr.exprTree(oper);
        }
    }

    @Override
    protected void exprTree(Statement statement) {
        if (compareExpr == null) {
            super.exprTree(statement);
        } else {
            compareExpr.exprTree(statement);
        }
    }

    @Override
    public Statement nil() {
        if (compareExpr == null) {
            if (top.getOper() != null) {
                return top;
            } else {
                return top.getLeft();
            }
        } else {
            return compareExpr.nil();
        }
    }
}
