package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

/**
 * 表与数据库选项解析器。
 *
 * <p>使用 {@code setExprTypes(...)} 分发引擎、字符集、排序规则、注释、行格式
 * 和加密选项，并在查询、分区或语句结束处规约。</p>
 */
final class TableOptionsExpr extends DdlSupportExpr {
    private final DdlStatement statement;

    TableOptionsExpr(
            DdlSupportExpr owner,
            DdlStatement statement
    ) {
        super(owner);
        this.statement = statement;
        nextOptions();
    }

    private void nextOptions() {
        setExprTypes(
                ExprType.DEFAULT,
                ExprType.ENGINE,
                ExprType.CHARSET,
                ExprType.CHARACTER,
                ExprType.COLLATE,
                ExprType.COMMENT,
                ExprType.AUTO_INCREMENT,
                ExprType.ROW_FORMAT,
                ExprType.ENCRYPTION,
                ExprType.USING,
                ExprType.NIL
        );
    }

    @Override
    protected Statement exprDefault(ExprInfo exprInfo)
            throws AntlrException {
        push();
        setExprTypes(
                ExprType.CHARSET,
                ExprType.CHARACTER,
                ExprType.COLLATE
        );
        return expr();
    }

    @Override
    protected Statement exprEngine(ExprInfo exprInfo)
            throws AntlrException {
        return addOption("ENGINE");
    }

    @Override
    protected Statement exprCharset(ExprInfo exprInfo)
            throws AntlrException {
        return addOption("CHARSET");
    }

    @Override
    protected Statement exprCharacter(ExprInfo exprInfo)
            throws AntlrException {
        push();
        expectType(ExprType.SET);
        return addOptionValue("CHARACTER_SET");
    }

    @Override
    protected Statement exprCollate(ExprInfo exprInfo)
            throws AntlrException {
        return addOption("COLLATE");
    }

    @Override
    protected Statement exprComment(ExprInfo exprInfo)
            throws AntlrException {
        return addOption("COMMENT");
    }

    @Override
    protected Statement exprAutoIncrement(ExprInfo exprInfo)
            throws AntlrException {
        return addOption("AUTO_INCREMENT");
    }

    @Override
    protected Statement exprRowFormat(ExprInfo exprInfo)
            throws AntlrException {
        return addOption("ROW_FORMAT");
    }

    @Override
    protected Statement exprEncryption(ExprInfo exprInfo)
            throws AntlrException {
        return addOption("ENCRYPTION");
    }

    @Override
    protected Statement exprUsing(ExprInfo exprInfo)
            throws AntlrException {
        return addOption("USING");
    }

    private Statement addOption(String optionName)
            throws AntlrException {
        push();
        return addOptionValue(optionName);
    }

    private Statement addOptionValue(String optionName)
            throws AntlrException {
        consumeOptionalEquals();
        if (isEnd()) {
            throw syntaxError(
                    optionName + "之后需要值",
                    current()
            );
        }
        int valueStart = current().getStart();
        consumeExpressionAtom();
        statement.getTableOptions().add(
                new DdlStatement.TableOption(
                        optionName,
                        rawFragment(
                                valueStart,
                                lastConsumedEnd
                        )
                )
        );
        if (isSymbol(ExprType.COMMA)) {
            consume();
            if (isEnd()) {
                throw syntaxError(
                        "DDL表选项之后不能有尾随逗号",
                        current()
                );
            }
        }
        nextOptions();
        return expr();
    }

    @Override
    protected Statement exprNil(ExprInfo exprInfo)
            throws AntlrException {
        if (isOptionEnd(exprInfo)) {
            return super.exprNil(exprInfo);
        }
        throw syntaxError(
                "不支持的DDL表选项：" + exprInfo.getInfo(),
                exprInfo
        );
    }

    private boolean isOptionEnd(ExprInfo exprInfo) {
        if (exprInfo == null) {
            return true;
        }
        ExprType type = exprInfo.getExprType();
        return type == ExprType.ACC
                || type == ExprType.SEMICOLON
                || type == ExprType.SELECT
                || type == ExprType.WITH
                || type == ExprType.AS
                || type == ExprType.PARTITION;
    }

    @Override
    public Statement nil() {
        return statement;
    }
}
