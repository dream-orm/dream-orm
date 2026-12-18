package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

import java.util.ArrayList;
import java.util.List;

/**
 * DROP 语句解析器。
 *
 * <p>通过 {@code setExprTypes(...)} 分发临时表、表、视图、数据库和索引删除。</p>
 */
public final class DropDdlExpr extends DdlSupportExpr {
    private DdlStatement statement;
    private boolean temporary;

    public DropDdlExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.DROP);
    }

    DropDdlExpr(DdlSupportExpr owner) {
        super(owner);
        setExprTypes(ExprType.DROP);
    }

    @Override
    protected Statement exprDrop(ExprInfo exprInfo)
            throws AntlrException {
        push();
        setExprTypes(
                ExprType.TEMPORARY,
                ExprType.TABLE,
                ExprType.VIEW,
                ExprType.DATABASE,
                ExprType.SCHEMA,
                ExprType.INDEX
        );
        return expr();
    }

    @Override
    protected Statement exprTemporary(ExprInfo exprInfo)
            throws AntlrException {
        temporary = true;
        push();
        setExprTypes(ExprType.TABLE);
        return expr();
    }

    @Override
    protected Statement exprTable(ExprInfo exprInfo)
            throws AntlrException {
        push();
        DdlStatement ddl = new DdlStatement(
                DdlStatement.Kind.DROP_TABLE
        );
        ddl.setTemporary(temporary);
        parseIfExists(ddl);
        List<Statement> names = new ArrayList<>();
        names.add(parseName());
        while (isSymbol(ExprType.COMMA)) {
            consume();
            names.add(parseName());
        }
        ddl.setNames(names);
        if (consumeType(ExprType.CASCADE)) {
            ddl.setBehavior("CASCADE");
        } else if (consumeType(ExprType.RESTRICT)) {
            ddl.setBehavior("RESTRICT");
        }
        return finish(ddl);
    }

    @Override
    protected Statement exprView(ExprInfo exprInfo)
            throws AntlrException {
        if (temporary) {
            throw syntaxError(
                    "TEMPORARY之后需要TABLE",
                    exprInfo
            );
        }
        push();
        DdlStatement ddl = new DdlStatement(
                DdlStatement.Kind.DROP_VIEW
        );
        parseIfExists(ddl);
        List<Statement> names = new ArrayList<>();
        names.add(parseName());
        while (isSymbol(ExprType.COMMA)) {
            consume();
            if (isEnd()) {
                throw syntaxError(
                        "DROP VIEW之后不能有尾随逗号",
                        current()
                );
            }
            names.add(parseName());
        }
        ddl.setNames(names);
        if (consumeType(ExprType.CASCADE)) {
            ddl.setBehavior("CASCADE");
        } else if (consumeType(ExprType.RESTRICT)) {
            ddl.setBehavior("RESTRICT");
        }
        return finish(ddl);
    }

    @Override
    protected Statement exprDatabase(ExprInfo exprInfo)
            throws AntlrException {
        return dropDatabase(exprInfo);
    }

    @Override
    protected Statement exprSchema(ExprInfo exprInfo)
            throws AntlrException {
        return dropDatabase(exprInfo);
    }

    private Statement dropDatabase(ExprInfo exprInfo)
            throws AntlrException {
        if (temporary) {
            throw syntaxError(
                    "TEMPORARY之后需要TABLE",
                    exprInfo
            );
        }
        push();
        DdlStatement ddl = new DdlStatement(
                DdlStatement.Kind.DROP_DATABASE
        );
        parseIfExists(ddl);
        ddl.setName(parseName());
        return finish(ddl);
    }

    @Override
    protected Statement exprIndex(ExprInfo exprInfo)
            throws AntlrException {
        if (temporary) {
            throw syntaxError(
                    "TEMPORARY之后需要TABLE",
                    exprInfo
            );
        }
        push();
        DdlStatement ddl = new DdlStatement(
                DdlStatement.Kind.DROP_INDEX
        );
        parseIfExists(ddl);
        ddl.setName(parseName());
        expectType(ExprType.ON);
        ddl.setTargetTable(parseName());
        return finish(ddl);
    }

    private Statement finish(DdlStatement ddl) throws AntlrException {
        statement = ddl;
        setExprTypes(ExprType.NIL);
        return expr();
    }

    private void parseIfExists(DdlStatement ddl) throws AntlrException {
        if (consumeType(ExprType.IF)) {
            expectType(ExprType.EXISTS);
            ddl.setIfExists(true);
        }
    }

    @Override
    public Statement nil() {
        return statement;
    }
}
