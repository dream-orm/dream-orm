package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

/**
 * ALTER 语句解析器。
 *
 * <p>使用 {@code setExprTypes(...)} 分发视图属性、数据库属性和表修改入口。</p>
 */
public final class AlterDdlExpr extends DdlSupportExpr {
    private DdlStatement statement;
    private String viewAlgorithm;
    private String viewDefiner;
    private String viewSqlSecurity;

    public AlterDdlExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.ALTER);
    }

    AlterDdlExpr(DdlSupportExpr owner) {
        super(owner);
        setExprTypes(ExprType.ALTER);
    }

    @Override
    protected Statement exprAlter(ExprInfo exprInfo)
            throws AntlrException {
        push();
        return prepareAfterAttributes();
    }

    private Statement prepareAfterAttributes() throws AntlrException {
        setExprTypes(
                ExprType.ALGORITHM,
                ExprType.DEFINER,
                ExprType.SQL,
                ExprType.VIEW,
                ExprType.TABLE,
                ExprType.DATABASE,
                ExprType.SCHEMA
        );
        return expr();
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
        return prepareAfterAttributes();
    }

    @Override
    protected Statement exprDefiner(ExprInfo exprInfo)
            throws AntlrException {
        if (viewDefiner != null) {
            throw syntaxError("视图DEFINER重复定义", exprInfo);
        }
        viewDefiner = new DdlViewBodyExpr(this).parseDefiner();
        return prepareAfterAttributes();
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
        return prepareAfterAttributes();
    }

    @Override
    protected Statement exprView(ExprInfo exprInfo)
            throws AntlrException {
        push();
        DdlStatement view = new DdlStatement(
                DdlStatement.Kind.ALTER_VIEW
        );
        applyViewOptions(view);
        new DdlViewBodyExpr(this, view).parseBody(false);
        return finish(view);
    }

    @Override
    protected Statement exprTable(ExprInfo exprInfo)
            throws AntlrException {
        if (hasViewOptions()) {
            throw syntaxError("ALTER TABLE不支持视图属性", exprInfo);
        }
        push();
        DdlStatement table = new DdlStatement(
                DdlStatement.Kind.ALTER_TABLE
        );
        table.setName(parseName());
        new AlterTableBodyExpr(this, table).expr();
        if (table.getAlterActions().isEmpty()
                && table.getTableOptions().isEmpty()) {
            throw syntaxError(
                    "ALTER TABLE之后需要操作或执行选项",
                    current()
            );
        }
        return finish(table);
    }

    @Override
    protected Statement exprDatabase(ExprInfo exprInfo)
            throws AntlrException {
        return alterDatabase(exprInfo);
    }

    @Override
    protected Statement exprSchema(ExprInfo exprInfo)
            throws AntlrException {
        return alterDatabase(exprInfo);
    }

    private Statement alterDatabase(ExprInfo exprInfo)
            throws AntlrException {
        if (hasViewOptions()) {
            throw syntaxError(
                    "ALTER DATABASE不支持视图属性",
                    exprInfo
            );
        }
        push();
        DdlStatement database = new DdlStatement(
                DdlStatement.Kind.ALTER_DATABASE
        );
        if (!new DdlAlterOptionExpr(this).isDatabaseOptionStart()) {
            database.setName(parseName());
        }
        new TableOptionsExpr(this, database).expr();
        new DdlAlterOptionExpr(this).validateDatabaseOptions(database);
        if (database.getTableOptions().isEmpty()) {
            throw syntaxError(
                    "ALTER DATABASE之后需要数据库选项",
                    current()
            );
        }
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
