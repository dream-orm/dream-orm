package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.BraceStatement;
import com.dream.antlr.smt.PackageStatement;
import com.dream.antlr.smt.Statement;

/**
 * SQL 解析入口。
 * 识别完整语句或多条语句，将输入解析为 PackageStatement 并作为方言翻译的根 AST。
 */
public class PackageExpr extends SqlExpr {
    private final PackageStatement statement = new PackageStatement();

    public PackageExpr(ExprReader exprReader, MyFunctionFactory myFunctionFactory) {
        super(exprReader, myFunctionFactory);
        setExprTypes(
                ExprType.LBRACE,
                ExprType.INVOKER,
                ExprType.SELECT,
                ExprType.INSERT,
                ExprType.UPDATE,
                ExprType.DELETE,
                ExprType.CREATE,
                ExprType.ALTER,
                ExprType.DROP,
                ExprType.RENAME,
                ExprType.TRUNCATE,
                ExprType.LOAD,
                ExprType.TABLE,
                ExprType.WITH,
                ExprType.REPLACE,
                ExprType.VALUES,
                ExprType.ACC
        );
    }

    @Override
    protected Statement exprLBrace(ExprInfo exprInfo) throws AntlrException {
        push();
        BraceStatement braceStatement = new BraceStatement();
        braceStatement.setStatement(this.expr());
        statement.setStatement(braceStatement);
        setExprTypes(ExprType.RBRACE);
        return expr();
    }

    @Override
    protected Statement exprRBrace(ExprInfo exprInfo) throws AntlrException {
        push();
        setExprTypes(ExprType.SEMICOLON, ExprType.ACC);
        return expr();
    }

    @Override
    protected Statement exprInvoker(ExprInfo exprInfo) throws AntlrException {
        InvokerExpr invokerExpr = new InvokerExpr(exprReader, myFunctionFactory);
        statement.setStatement(invokerExpr.expr());
        setExprTypes(ExprType.SEMICOLON, ExprType.ACC);
        return expr();
    }

    @Override
    protected Statement exprSelect(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprInsert(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprUpdate(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprDelete(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprCreate(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprAlter(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprDrop(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprRename(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprTruncate(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprLoad(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprTable(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprWith(ExprInfo exprInfo) throws AntlrException {
        WithExpr withExpr = new WithExpr(exprReader, myFunctionFactory);
        statement.setStatement(withExpr.expr());
        setExprTypes(ExprType.SEMICOLON, ExprType.ACC);
        return expr();
    }

    @Override
    protected Statement exprReplace(ExprInfo exprInfo) throws AntlrException {
        return exprDML(exprInfo);
    }

    @Override
    protected Statement exprValues(ExprInfo exprInfo) throws AntlrException {
        statement.setStatement(
                new TableValueExpr(exprReader, myFunctionFactory).expr()
        );
        setExprTypes(ExprType.SEMICOLON, ExprType.ACC);
        return expr();
    }

    protected Statement exprDML(ExprInfo exprInfo) throws AntlrException {
        DMLExpr dmlExpr = new DMLExpr(exprReader, myFunctionFactory);
        statement.setStatement(dmlExpr.expr());
        setExprTypes(ExprType.SEMICOLON, ExprType.ACC);
        return expr();
    }

    @Override
    protected Statement exprSemicolon(ExprInfo exprInfo) throws AntlrException {
        push();
        statement.setSemicolon(true);
        setExprTypes(ExprType.ACC);
        return expr();
    }

    @Override
    protected Statement exprAcc(ExprInfo exprInfo) throws AntlrException {
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement nil() {
        return statement;
    }
}
