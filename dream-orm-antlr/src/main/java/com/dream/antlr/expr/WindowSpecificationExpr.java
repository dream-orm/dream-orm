package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.SymbolStatement;
import com.dream.antlr.smt.WindowSpecificationStatement;

/**
 * 括号内的窗口定义：
 * [基础窗口] [PARTITION BY ...] [ORDER BY ...] [窗口帧]。
 */
public class WindowSpecificationExpr extends SqlExpr {
    private final WindowSpecificationStatement specificationStatement =
            new WindowSpecificationStatement();

    public WindowSpecificationExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.LBRACE);
    }

    @Override
    protected Statement exprLBrace(ExprInfo exprInfo) throws AntlrException {
        push();
        ExprInfo current = exprReader.getLastInfo();

        if (isBaseWindowName(current)) {
            specificationStatement.setBaseWindowName(toSymbol(current));
            push();
            current = exprReader.getLastInfo();
        }
        if (isType(current, ExprType.PARTITION)) {
            specificationStatement.setPartitionStatement(
                    new PartitionExpr(exprReader, myFunctionFactory).expr()
            );
            current = exprReader.getLastInfo();
        }
        if (isType(current, ExprType.ORDER)) {
            specificationStatement.setOrderStatement(
                    new OrderExpr(exprReader, myFunctionFactory).expr()
            );
            current = exprReader.getLastInfo();
        }
        if (isFrameUnit(current)) {
            specificationStatement.setFrameStatement(
                    new WindowFrameExpr(exprReader, myFunctionFactory).expr()
            );
            current = exprReader.getLastInfo();
        }

        if (!isType(current, ExprType.RBRACE)) {
            throw syntaxError(current, "窗口定义缺少右括号");
        }
        push();
        return specificationStatement;
    }

    private boolean isBaseWindowName(ExprInfo exprInfo) {
        return isType(exprInfo, ExprType.SINGLE_MARK)
                || (isType(exprInfo, ExprType.LETTER)
                && !isFrameUnit(exprInfo));
    }

    private boolean isFrameUnit(ExprInfo exprInfo) {
        if (exprInfo == null) {
            return false;
        }
        String word = exprInfo.getInfo();
        return "ROWS".equalsIgnoreCase(word)
                || "RANGE".equalsIgnoreCase(word)
                || "GROUPS".equalsIgnoreCase(word);
    }

    private Statement toSymbol(ExprInfo exprInfo) {
        if (exprInfo.getExprType() == ExprType.SINGLE_MARK) {
            return new SymbolStatement.SingleMarkStatement(exprInfo.getInfo());
        }
        return new SymbolStatement.LetterStatement(exprInfo.getInfo());
    }

    private boolean isType(ExprInfo exprInfo, ExprType exprType) {
        return exprInfo != null && exprInfo.getExprType() == exprType;
    }

    private AntlrException syntaxError(ExprInfo exprInfo, String message) {
        int position = exprInfo == null ? -1 : exprInfo.getStart();
        return new AntlrException(
                AntlrException.format(
                        "SQL语法错误：" + message,
                        exprReader.getSource(),
                        position
                ),
                exprReader.getSource(),
                position
        );
    }

    @Override
    public Statement nil() {
        return specificationStatement;
    }

    /**
     * 窗口 PARTITION BY 子句解析器。
     * 解析 PARTITION BY 后的一个或多个分区表达式，并生成对应 AST 节点。
     */
    public static class PartitionExpr extends HelperExpr {
        private WindowSpecificationStatement.PartitionStatement partitionStatement;

        public PartitionExpr(
                ExprReader exprReader,
                MyFunctionFactory myFunctionFactory
        ) {
            this(
                    exprReader,
                    () -> new ColumnExpr(exprReader, myFunctionFactory),
                    myFunctionFactory
            );
        }

        public PartitionExpr(
                ExprReader exprReader,
                Helper helper,
                MyFunctionFactory myFunctionFactory
        ) {
            super(exprReader, helper, myFunctionFactory);
            setExprTypes(ExprType.PARTITION);
        }

        @Override
        protected Statement exprPartition(ExprInfo exprInfo) throws AntlrException {
            partitionStatement =
                    new WindowSpecificationStatement.PartitionStatement();
            push();
            setExprTypes(ExprType.BY);
            return expr();
        }

        @Override
        protected Statement exprBy(ExprInfo exprInfo) throws AntlrException {
            push();
            setExprTypes(ExprType.HELP);
            return expr();
        }

        @Override
        protected Statement exprHelp(Statement statement) throws AntlrException {
            partitionStatement.setStatement(statement);
            setExprTypes(ExprType.NIL);
            return expr();
        }

        @Override
        protected Statement nil() {
            return partitionStatement;
        }
    }
}
