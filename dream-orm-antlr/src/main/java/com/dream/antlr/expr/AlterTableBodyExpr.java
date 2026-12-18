package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

/**
 * ALTER TABLE 动作与选项列表解析器。
 *
 * <p>使用 {@code setExprTypes(...)} 在表选项、执行策略和结构修改动作之间
 * 持续分发，直到表名之后的子句结束。</p>
 */
final class AlterTableBodyExpr extends DdlSupportExpr {
    private final DdlStatement statement;

    AlterTableBodyExpr(
            DdlSupportExpr owner,
            DdlStatement statement
    ) {
        super(owner);
        this.statement = statement;
        setClauseTypes();
    }

    private void setClauseTypes() {
        setExprTypes(
                ExprType.ALGORITHM,
                ExprType.LOCK,
                ExprType.ENGINE,
                ExprType.AUTO_INCREMENT,
                ExprType.COMMENT,
                ExprType.ROW_FORMAT,
                ExprType.CHARSET,
                ExprType.ENCRYPTION,
                ExprType.DEFAULT,
                ExprType.CHARACTER,
                ExprType.COLLATE,
                ExprType.ALTER,
                ExprType.ADD,
                ExprType.DROP,
                ExprType.TRUNCATE,
                ExprType.REORGANIZE,
                ExprType.CONVERT,
                ExprType.MODIFY,
                ExprType.CHANGE,
                ExprType.RENAME,
                ExprType.NIL
        );
    }

    @Override
    protected Statement exprAlgorithm(ExprInfo exprInfo)
            throws AntlrException {
        return alterExecutionOption();
    }

    @Override
    protected Statement exprLock(ExprInfo exprInfo)
            throws AntlrException {
        return alterExecutionOption();
    }

    private Statement alterExecutionOption() throws AntlrException {
        new DdlAlterOptionExpr(this).parseExecution(statement);
        return nextOption();
    }

    @Override
    protected Statement exprEngine(ExprInfo exprInfo)
            throws AntlrException {
        return alterTableOption();
    }

    @Override
    protected Statement exprAutoIncrement(ExprInfo exprInfo)
            throws AntlrException {
        return alterTableOption();
    }

    @Override
    protected Statement exprComment(ExprInfo exprInfo)
            throws AntlrException {
        return alterTableOption();
    }

    @Override
    protected Statement exprRowFormat(ExprInfo exprInfo)
            throws AntlrException {
        return alterTableOption();
    }

    @Override
    protected Statement exprCharset(ExprInfo exprInfo)
            throws AntlrException {
        return alterTableOption();
    }

    @Override
    protected Statement exprEncryption(ExprInfo exprInfo)
            throws AntlrException {
        return alterTableOption();
    }

    @Override
    protected Statement exprDefault(ExprInfo exprInfo)
            throws AntlrException {
        return alterTableOption();
    }

    @Override
    protected Statement exprCharacter(ExprInfo exprInfo)
            throws AntlrException {
        return alterTableOption();
    }

    @Override
    protected Statement exprCollate(ExprInfo exprInfo)
            throws AntlrException {
        return alterTableOption();
    }

    private Statement alterTableOption() throws AntlrException {
        new DdlAlterOptionExpr(this).parseTableOption(statement);
        return nextOption();
    }

    @Override
    protected Statement exprAlter(ExprInfo exprInfo)
            throws AntlrException {
        return alterAction();
    }

    @Override
    protected Statement exprAdd(ExprInfo exprInfo)
            throws AntlrException {
        return alterAction();
    }

    @Override
    protected Statement exprDrop(ExprInfo exprInfo)
            throws AntlrException {
        return alterAction();
    }

    @Override
    protected Statement exprTruncate(ExprInfo exprInfo)
            throws AntlrException {
        return alterAction();
    }

    @Override
    protected Statement exprReorganize(ExprInfo exprInfo)
            throws AntlrException {
        return alterAction();
    }

    @Override
    protected Statement exprConvert(ExprInfo exprInfo)
            throws AntlrException {
        return alterAction();
    }

    @Override
    protected Statement exprModify(ExprInfo exprInfo)
            throws AntlrException {
        return alterAction();
    }

    @Override
    protected Statement exprChange(ExprInfo exprInfo)
            throws AntlrException {
        return alterAction();
    }

    @Override
    protected Statement exprRename(ExprInfo exprInfo)
            throws AntlrException {
        return alterAction();
    }

    private Statement alterAction() throws AntlrException {
        statement.getAlterActions().add(
                (DdlStatement.AlterAction)
                        new AlterActionExpr(this).expr()
        );
        return nextAction();
    }

    private Statement nextOption() throws AntlrException {
        if (isSymbol(ExprType.COMMA)) {
            consume();
            if (isEnd()) {
                throw syntaxError(
                        "ALTER TABLE选项之后不能有尾随逗号",
                        current()
                );
            }
        }
        setClauseTypes();
        return expr();
    }

    private Statement nextAction() throws AntlrException {
        if (isSymbol(ExprType.COMMA)) {
            consume();
            if (isEnd()) {
                throw syntaxError(
                        "ALTER TABLE动作之后不能有尾随逗号",
                        current()
                );
            }
            setClauseTypes();
            return expr();
        }
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    public Statement nil() {
        return statement;
    }
}
