package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

/**
 * CREATE 语句解析器。
 *
 * <p>使用 {@code setExprTypes(...)} 分发 OR REPLACE、临时表、索引类型、
 * 视图属性和 CREATE 对象类型，最终构造统一的 {@link DdlStatement}。</p>
 */
public final class CreateDdlExpr extends DdlSupportExpr {
    private DdlStatement statement;
    private boolean replace;
    private boolean temporary;
    private boolean unique;
    private String indexType;
    private String viewAlgorithm;
    private String viewDefiner;
    private String viewSqlSecurity;

    public CreateDdlExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.CREATE);
    }

    CreateDdlExpr(DdlSupportExpr owner) {
        super(owner);
        setExprTypes(ExprType.CREATE);
    }

    @Override
    protected Statement exprCreate(ExprInfo exprInfo) throws AntlrException {
        push();
        return prepareAfterModifiers();
    }

    private Statement prepareAfterModifiers() throws AntlrException {
        setExprTypes(
                ExprType.OR,
                ExprType.TEMPORARY,
                ExprType.UNIQUE,
                ExprType.FULLTEXT,
                ExprType.SPATIAL,
                ExprType.ALGORITHM,
                ExprType.DEFINER,
                ExprType.SQL,
                ExprType.INDEX,
                ExprType.TABLE,
                ExprType.VIEW,
                ExprType.DATABASE,
                ExprType.SCHEMA
        );
        return expr();
    }

    @Override
    protected Statement exprOr(ExprInfo exprInfo) throws AntlrException {
        if (replace) {
            throw syntaxError("CREATE OR REPLACE重复定义", exprInfo);
        }
        push();
        setExprTypes(ExprType.REPLACE);
        return expr();
    }

    @Override
    protected Statement exprReplace(ExprInfo exprInfo)
            throws AntlrException {
        replace = true;
        push();
        return prepareAfterModifiers();
    }

    @Override
    protected Statement exprTemporary(ExprInfo exprInfo)
            throws AntlrException {
        if (temporary) {
            throw syntaxError("TEMPORARY重复定义", exprInfo);
        }
        temporary = true;
        push();
        return prepareAfterModifiers();
    }

    @Override
    protected Statement exprUnique(ExprInfo exprInfo)
            throws AntlrException {
        if (unique || indexType != null) {
            throw syntaxError("索引类型重复定义", exprInfo);
        }
        unique = true;
        push();
        return prepareAfterModifiers();
    }

    @Override
    protected Statement exprFullText(ExprInfo exprInfo)
            throws AntlrException {
        return setIndexType("FULLTEXT", exprInfo);
    }

    @Override
    protected Statement exprSpatial(ExprInfo exprInfo)
            throws AntlrException {
        return setIndexType("SPATIAL", exprInfo);
    }

    private Statement setIndexType(
            String type,
            ExprInfo exprInfo
    ) throws AntlrException {
        if (unique || indexType != null) {
            throw syntaxError("索引类型重复定义", exprInfo);
        }
        indexType = type;
        push();
        return prepareAfterModifiers();
    }

    @Override
    protected Statement exprAlgorithm(ExprInfo exprInfo)
            throws AntlrException {
        if (viewAlgorithm != null) {
            throw syntaxError("视图ALGORITHM重复定义", exprInfo);
        }
        push();
        consumeOptionalEquals();
        ExprInfo value = consumeToken("视图ALGORITHM");
        String algorithm = upper(value);
        if (!"UNDEFINED".equals(algorithm)
                && !"MERGE".equals(algorithm)
                && !"TEMPTABLE".equals(algorithm)) {
            throw syntaxError(
                    "ALGORITHM仅支持UNDEFINED、MERGE或TEMPTABLE",
                    value
            );
        }
        viewAlgorithm = algorithm;
        return prepareAfterModifiers();
    }

    @Override
    protected Statement exprDefiner(ExprInfo exprInfo)
            throws AntlrException {
        if (viewDefiner != null) {
            throw syntaxError("视图DEFINER重复定义", exprInfo);
        }
        viewDefiner = new DdlViewBodyExpr(this).parseDefiner();
        return prepareAfterModifiers();
    }

    @Override
    protected Statement exprSql(ExprInfo exprInfo) throws AntlrException {
        if (viewSqlSecurity != null) {
            throw syntaxError(
                    "视图SQL SECURITY重复定义",
                    exprInfo
            );
        }
        push();
        setExprTypes(ExprType.SECURITY);
        return expr();
    }

    @Override
    protected Statement exprSecurity(ExprInfo exprInfo)
            throws AntlrException {
        push();
        consumeOptionalEquals();
        ExprInfo value = consumeToken("SQL SECURITY");
        String security = upper(value);
        if (!"DEFINER".equals(security)
                && !"INVOKER".equals(security)) {
            throw syntaxError(
                    "SQL SECURITY仅支持DEFINER或INVOKER",
                    value
            );
        }
        viewSqlSecurity = security;
        return prepareAfterModifiers();
    }

    @Override
    protected Statement exprIndex(ExprInfo exprInfo)
            throws AntlrException {
        if (temporary || replace || hasViewOptions()) {
            throw syntaxError(
                    "CREATE INDEX不支持视图属性、TEMPORARY或OR REPLACE",
                    exprInfo
            );
        }
        DdlStatement index = new DdlStatement(
                DdlStatement.Kind.CREATE_INDEX
        );
        index.setUnique(unique);
        index.setIndexType(indexType);
        new CreateIndexDdlExpr(this, index).parse();
        return finish(index);
    }

    @Override
    protected Statement exprTable(ExprInfo exprInfo)
            throws AntlrException {
        if (unique || indexType != null) {
            throw syntaxError(
                    (unique ? "UNIQUE" : indexType) + "之后需要INDEX",
                    exprInfo
            );
        }
        if (replace || hasViewOptions()) {
            throw syntaxError(
                    "CREATE TABLE不支持视图属性或OR REPLACE",
                    exprInfo
            );
        }
        DdlStatement table = new DdlStatement(
                DdlStatement.Kind.CREATE_TABLE
        );
        table.setTemporary(temporary);
        new CreateTableDdlExpr(this, table).parse();
        return finish(table);
    }

    @Override
    protected Statement exprView(ExprInfo exprInfo)
            throws AntlrException {
        validateViewCreate(exprInfo);
        DdlStatement view = new DdlStatement(
                DdlStatement.Kind.CREATE_VIEW
        );
        view.setReplace(replace);
        applyViewOptions(view);
        new DdlViewBodyExpr(this, view).parseBody(true);
        return finish(view);
    }

    private void validateViewCreate(ExprInfo exprInfo)
            throws AntlrException {
        if (temporary) {
            throw syntaxError("TEMPORARY之后需要TABLE", exprInfo);
        }
        if (unique || indexType != null) {
            throw syntaxError(
                    (unique ? "UNIQUE" : indexType) + "之后需要INDEX",
                    exprInfo
            );
        }
    }

    @Override
    protected Statement exprDatabase(ExprInfo exprInfo)
            throws AntlrException {
        return createDatabase("DATABASE", exprInfo);
    }

    @Override
    protected Statement exprSchema(ExprInfo exprInfo)
            throws AntlrException {
        return createDatabase("SCHEMA", exprInfo);
    }

    private Statement createDatabase(
            String source,
            ExprInfo exprInfo
    ) throws AntlrException {
        if (replace || temporary || unique || indexType != null) {
            throw syntaxError(
                    "CREATE " + source + "不支持该修饰符",
                    exprInfo
            );
        }
        if (hasViewOptions()) {
            throw syntaxError(
                    "CREATE DATABASE不支持视图属性",
                    exprInfo
            );
        }
        DdlStatement database = new DdlStatement(
                DdlStatement.Kind.CREATE_DATABASE
        );
        push();
        if (consumeType(ExprType.IF)) {
            expectType(ExprType.NOT);
            expectType(ExprType.EXISTS);
            database.setIfNotExists(true);
        }
        database.setName(parseName());
        new TableOptionsExpr(this, database).expr();
        new DdlAlterOptionExpr(this).validateDatabaseOptions(database);
        return finish(database);
    }

    private boolean hasViewOptions() {
        return viewAlgorithm != null
                || viewDefiner != null
                || viewSqlSecurity != null;
    }

    private void applyViewOptions(DdlStatement view) {
        view.setViewAlgorithm(viewAlgorithm);
        view.setViewDefiner(viewDefiner);
        view.setViewSqlSecurity(viewSqlSecurity);
    }

    private Statement finish(DdlStatement ddlStatement)
            throws AntlrException {
        statement = ddlStatement;
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    public Statement nil() {
        return statement;
    }
}
