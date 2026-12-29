package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

/**
 * DDL 顶层语句解析入口。
 */
public class DdlExpr extends DdlSupportExpr {
    private DdlStatement statement;

    public DdlExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(
                ExprType.CREATE,
                ExprType.ALTER,
                ExprType.DROP,
                ExprType.RENAME,
                ExprType.TRUNCATE
        );
    }

    @Override
    protected Statement exprCreate(ExprInfo exprInfo) throws AntlrException {
        return finishStatement(
                (DdlStatement) new CreateDdlExpr(this).expr()
        );
    }

    @Override
    protected Statement exprAlter(ExprInfo exprInfo) throws AntlrException {
        return finishStatement(
                (DdlStatement) new AlterDdlExpr(this).expr()
        );
    }

    @Override
    protected Statement exprDrop(ExprInfo exprInfo) throws AntlrException {
        return finishStatement(
                (DdlStatement) new DropDdlExpr(this).expr()
        );
    }

    @Override
    protected Statement exprRename(ExprInfo exprInfo) throws AntlrException {
        return finishStatement(
                (DdlStatement) new RenameDdlExpr(this).expr()
        );
    }

    @Override
    protected Statement exprTruncate(ExprInfo exprInfo) throws AntlrException {
        return finishStatement(
                (DdlStatement) new TruncateDdlExpr(this).expr()
        );
    }

    private Statement finishStatement(DdlStatement ddlStatement)
            throws AntlrException {
        if (!isEnd()) {
            throw syntaxError(
                    "DDL语句末尾存在无法识别的内容",
                    current()
            );
        }
        statement = ddlStatement;
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    public Statement nil() {
        return statement;
    }
}
