package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

/**
 * 表级约束解析器。
 *
 * <p>使用 {@code setExprTypes(...)} 分发主键、唯一、索引、外键和 CHECK
 * 约束，并保留约束名的可选前缀状态。</p>
 */
public final class TableConstraintExpr extends DdlSupportExpr {
    private DdlStatement.TableConstraint statement;
    private Statement constraintName;

    public TableConstraintExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        init();
    }

    TableConstraintExpr(DdlSupportExpr owner) {
        super(owner);
        init();
    }

    /**
     * 判断当前 token 是否开始一个表级约束。
     */
    static boolean isStart(DdlSupportExpr owner) {
        return owner.isType(ExprType.CONSTRAINT)
                || owner.isType(ExprType.PRIMARY)
                || owner.isType(ExprType.UNIQUE)
                || owner.isType(ExprType.FULLTEXT)
                || owner.isType(ExprType.SPATIAL)
                || owner.isType(ExprType.KEY)
                || owner.isType(ExprType.INDEX)
                || owner.isType(ExprType.FOREIGN)
                || owner.isType(ExprType.CHECK);
    }

    private void init() {
        setExprTypes(
                ExprType.CONSTRAINT,
                ExprType.PRIMARY,
                ExprType.UNIQUE,
                ExprType.FULLTEXT,
                ExprType.SPATIAL,
                ExprType.KEY,
                ExprType.INDEX,
                ExprType.FOREIGN,
                ExprType.CHECK
        );
    }

    @Override
    protected Statement exprConstraint(ExprInfo exprInfo)
            throws AntlrException {
        push();
        if (!isConstraintType(current())) {
            constraintName = parseName();
        }
        setExprTypes(
                ExprType.PRIMARY,
                ExprType.UNIQUE,
                ExprType.FOREIGN,
                ExprType.CHECK
        );
        return expr();
    }

    private boolean isConstraintType(ExprInfo exprInfo) {
        if (exprInfo == null) {
            return false;
        }
        ExprType type = exprInfo.getExprType();
        return type == ExprType.PRIMARY
                || type == ExprType.UNIQUE
                || type == ExprType.FOREIGN
                || type == ExprType.CHECK;
    }

    @Override
    protected Statement exprPrimary(ExprInfo exprInfo)
            throws AntlrException {
        push();
        expectType(ExprType.KEY);
        DdlStatement.TableConstraint constraint =
                new DdlStatement.TableConstraint(
                        DdlStatement.TableConstraint.Type.PRIMARY_KEY
                );
        constraint.setName(constraintName);
        constraint.setColumns(new DdlIndexColumnListExpr(this).parse());
        new IndexOptionsExpr(
                this,
                constraint.getOptions(),
                true
        ).expr();
        return finish(constraint);
    }

    @Override
    protected Statement exprUnique(ExprInfo exprInfo)
            throws AntlrException {
        push();
        consumeType(ExprType.KEY);
        consumeType(ExprType.INDEX);
        Statement indexName = attrNameBeforeBrace();
        DdlStatement.TableConstraint constraint =
                new DdlStatement.TableConstraint(
                        DdlStatement.TableConstraint.Type.UNIQUE
                );
        constraint.setName(
                constraintName == null ? indexName : constraintName
        );
        constraint.setColumns(new DdlIndexColumnListExpr(this).parse());
        new IndexOptionsExpr(
                this,
                constraint.getOptions(),
                true
        ).expr();
        return finish(constraint);
    }

    @Override
    protected Statement exprFullText(ExprInfo exprInfo)
            throws AntlrException {
        return parseSpecialIndex(exprInfo);
    }

    @Override
    protected Statement exprSpatial(ExprInfo exprInfo)
            throws AntlrException {
        return parseSpecialIndex(exprInfo);
    }

    private Statement parseSpecialIndex(ExprInfo exprInfo)
            throws AntlrException {
        String indexType = upper(exprInfo);
        push();
        if (!consumeType(ExprType.KEY)
                && !consumeType(ExprType.INDEX)) {
            throw syntaxError(
                    indexType + "之后需要KEY或INDEX",
                    current()
            );
        }
        Statement indexName = attrNameBeforeBrace();
        DdlStatement.TableConstraint constraint =
                new DdlStatement.TableConstraint(
                        DdlStatement.TableConstraint.Type.INDEX
                );
        constraint.setName(
                constraintName == null ? indexName : constraintName
        );
        constraint.setIndexType(indexType);
        constraint.setColumns(new DdlIndexColumnListExpr(this).parse());
        new IndexOptionsExpr(
                this,
                constraint.getOptions(),
                true
        ).expr();
        return finish(constraint);
    }

    @Override
    protected Statement exprKey(ExprInfo exprInfo) throws AntlrException {
        return parseIndex();
    }

    @Override
    protected Statement exprIndex(ExprInfo exprInfo) throws AntlrException {
        return parseIndex();
    }

    private Statement parseIndex() throws AntlrException {
        push();
        Statement indexName = attrNameBeforeBrace();
        DdlStatement.TableConstraint constraint =
                new DdlStatement.TableConstraint(
                        DdlStatement.TableConstraint.Type.INDEX
                );
        constraint.setName(
                constraintName == null ? indexName : constraintName
        );
        constraint.setColumns(new DdlIndexColumnListExpr(this).parse());
        new IndexOptionsExpr(
                this,
                constraint.getOptions(),
                true
        ).expr();
        return finish(constraint);
    }

    @Override
    protected Statement exprForeign(ExprInfo exprInfo)
            throws AntlrException {
        push();
        expectType(ExprType.KEY);
        Statement foreignName = attrNameBeforeBrace();
        DdlStatement.TableConstraint constraint =
                new DdlStatement.TableConstraint(
                        DdlStatement.TableConstraint.Type.FOREIGN_KEY
                );
        constraint.setName(
                constraintName == null ? foreignName : constraintName
        );
        constraint.setColumns(new DdlIndexColumnListExpr(this).parse());
        expectType(ExprType.REFERENCES);
        constraint.setReferenceTable(parseName());
        constraint.setReferenceColumns(
                new DdlIndexColumnListExpr(this).parse()
        );
        new DdlColumnReferenceExpr(this)
                .parseForeignKeyActions(constraint);
        return finish(constraint);
    }

    @Override
    protected Statement exprCheck(ExprInfo exprInfo)
            throws AntlrException {
        push();
        DdlStatement.TableConstraint constraint =
                new DdlStatement.TableConstraint(
                        DdlStatement.TableConstraint.Type.CHECK
                );
        constraint.setName(constraintName);
        constraint.setCheckExpression(
                parseColumnExpression("CHECK表达式")
        );
        constraint.setCheckEnforced(
                new DdlColumnReferenceExpr(this).parseCheckEnforced()
        );
        return finish(constraint);
    }

    private Statement finish(DdlStatement.TableConstraint constraint)
            throws AntlrException {
        statement = constraint;
        setExprTypes(ExprType.NIL);
        return expr();
    }

    private Statement attrNameBeforeBrace() throws AntlrException {
        if (isSymbol(ExprType.LBRACE)) {
            return null;
        }
        return parseName();
    }

    @Override
    protected Statement exprErr(ExprInfo exprInfo)
            throws AntlrException {
        throw syntaxError("无法识别的表约束", exprInfo);
    }

    @Override
    public Statement nil() {
        return statement;
    }
}
