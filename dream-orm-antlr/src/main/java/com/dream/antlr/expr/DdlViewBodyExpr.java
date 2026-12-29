package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

/**
 * CREATE/ALTER VIEW 主体解析器。
 *
 * <p>负责视图列清单、AS 查询，以及尾部
 * {@code WITH [CASCADED | LOCAL] CHECK OPTION}。尾部可选子句通过
 * {@code setExprTypes(...)} 分发，避免继续在公共基类中堆积条件判断。</p>
 */
final class DdlViewBodyExpr extends DdlSupportExpr {
    private final DdlStatement statement;
    private String checkOption = "CASCADED";

    DdlViewBodyExpr(DdlSupportExpr owner) {
        super(owner);
        this.statement = null;
    }

    DdlViewBodyExpr(
            DdlSupportExpr owner,
            DdlStatement statement
    ) {
        super(owner);
        this.statement = statement;
    }

    Statement parseBody(boolean create) throws AntlrException {
        if (create) {
            expectType(ExprType.VIEW);
        }
        statement.setName(parseName());
        if (isSymbol(ExprType.LBRACE)) {
            statement.setViewColumns(parseNameList());
        }
        expectType(ExprType.AS);
        statement.setQuery(parseQueryExpression());
        setExprTypes(ExprType.WITH, ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprWith(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(
                ExprType.CASCADED,
                ExprType.LOCAL,
                ExprType.CHECK
        );
        return expr();
    }

    @Override
    protected Statement exprCascaded(ExprInfo exprInfo)
            throws AntlrException {
        checkOption = "CASCADED";
        push();
        setExprTypes(ExprType.CHECK);
        return expr();
    }

    @Override
    protected Statement exprLocal(ExprInfo exprInfo) throws AntlrException {
        checkOption = "LOCAL";
        push();
        setExprTypes(ExprType.CHECK);
        return expr();
    }

    @Override
    protected Statement exprCheck(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(ExprType.OPTION);
        return expr();
    }

    @Override
    protected Statement exprOption(ExprInfo exprInfo) throws AntlrException {
        statement.setCheckOption(checkOption);
        push();
        setExprTypes(ExprType.NIL);
        return expr();
    }

    /**
     * 解析 DEFINER 后面的用户与主机片段，保留原始写法。
     */
    String parseDefiner() throws AntlrException {
        consume();
        consumeOptionalEquals();
        if (current() == null || isEnd()) {
            throw syntaxError("DEFINER之后需要用户定义", current());
        }
        int start = current().getStart();
        consumeDefinerPart();
        if (isSymbol(ExprType.INVOKER)) {
            consume();
            if (current() == null || isEnd()) {
                throw syntaxError("@之后需要主机定义", current());
            }
            consumeDefinerPart();
        }
        return rawFragment(start, lastConsumedEnd);
    }

    private void consumeDefinerPart() throws AntlrException {
        consume();
        if (isSymbol(ExprType.LBRACE)) {
            captureBalancedParentheses();
        }
    }

    @Override
    public Statement nil() {
        return statement;
    }
}
