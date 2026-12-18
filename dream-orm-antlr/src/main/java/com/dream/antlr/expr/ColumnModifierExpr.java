package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

/**
 * 单个列修饰解析器。
 *
 * <p>使用 {@code setExprTypes(...)} 在 NULL、默认值、约束、字符集和生成列
 * 修饰之间分发，每次解析一个修饰后返回调用方。</p>
 */
final class ColumnModifierExpr extends DdlSupportExpr {
    private final DdlStatement.ColumnDefinition definition;

    ColumnModifierExpr(
            DdlSupportExpr owner,
            DdlStatement.ColumnDefinition definition
    ) {
        super(owner);
        this.definition = definition;
        setExprTypes(
                ExprType.NOT,
                ExprType.NULL,
                ExprType.DEFAULT,
                ExprType.AUTO_INCREMENT,
                ExprType.PRIMARY,
                ExprType.KEY,
                ExprType.UNIQUE,
                ExprType.COMMENT,
                ExprType.COLLATE,
                ExprType.CHARACTER,
                ExprType.ON,
                ExprType.CHECK,
                ExprType.REFERENCES,
                ExprType.UNSIGNED,
                ExprType.ZEROFILL,
                ExprType.BINARY,
                ExprType.GENERATED
        );
    }

    @Override
    protected Statement exprNot(ExprInfo exprInfo) throws AntlrException {
        push();
        expectType(ExprType.NULL);
        definition.addModifier(
                new DdlStatement.ColumnModifier(
                        DdlStatement.ColumnModifier.Type.NOT_NULL
                )
        );
        return done();
    }

    @Override
    protected Statement exprNull(ExprInfo exprInfo) throws AntlrException {
        push();
        definition.addModifier(
                new DdlStatement.ColumnModifier(
                        DdlStatement.ColumnModifier.Type.NULL
                )
        );
        return done();
    }

    @Override
    protected Statement exprDefault(ExprInfo exprInfo)
            throws AntlrException {
        push();
        DdlStatement.ColumnModifier modifier =
                new DdlStatement.ColumnModifier(
                        DdlStatement.ColumnModifier.Type.DEFAULT
                );
        modifier.setExpression(
                parseColumnExpression("DEFAULT值")
        );
        definition.addModifier(modifier);
        return done();
    }

    @Override
    protected Statement exprAutoIncrement(ExprInfo exprInfo)
            throws AntlrException {
        push();
        definition.addModifier(
                new DdlStatement.ColumnModifier(
                        DdlStatement.ColumnModifier.Type.AUTO_INCREMENT
                )
        );
        return done();
    }

    @Override
    protected Statement exprPrimary(ExprInfo exprInfo)
            throws AntlrException {
        push();
        expectType(ExprType.KEY);
        definition.addModifier(
                new DdlStatement.ColumnModifier(
                        DdlStatement.ColumnModifier.Type.PRIMARY_KEY
                )
        );
        return done();
    }

    @Override
    protected Statement exprKey(ExprInfo exprInfo) throws AntlrException {
        push();
        definition.addModifier(
                new DdlStatement.ColumnModifier(
                        DdlStatement.ColumnModifier.Type.PRIMARY_KEY
                )
        );
        return done();
    }

    @Override
    protected Statement exprUnique(ExprInfo exprInfo)
            throws AntlrException {
        push();
        consumeType(ExprType.KEY);
        definition.addModifier(
                new DdlStatement.ColumnModifier(
                        DdlStatement.ColumnModifier.Type.UNIQUE
                )
        );
        return done();
    }

    @Override
    protected Statement exprComment(ExprInfo exprInfo)
            throws AntlrException {
        push();
        ExprInfo literal = consume();
        DdlStatement.ColumnModifier modifier =
                new DdlStatement.ColumnModifier(
                        DdlStatement.ColumnModifier.Type.COMMENT
                );
        modifier.setValue(
                normalizeFragment(
                        literal.getStart(),
                        literal.getEnd()
                )
        );
        definition.addModifier(modifier);
        return done();
    }

    @Override
    protected Statement exprCollate(ExprInfo exprInfo)
            throws AntlrException {
        push();
        DdlStatement.ColumnModifier modifier =
                new DdlStatement.ColumnModifier(
                        DdlStatement.ColumnModifier.Type.COLLATE
                );
        modifier.setValue(
                upper(consumeToken("COLLATE值"))
        );
        definition.addModifier(modifier);
        return done();
    }

    @Override
    protected Statement exprCharacter(ExprInfo exprInfo)
            throws AntlrException {
        push();
        expectType(ExprType.SET);
        DdlStatement.ColumnModifier modifier =
                new DdlStatement.ColumnModifier(
                        DdlStatement.ColumnModifier.Type.CHARACTER_SET
                );
        modifier.setValue(
                upper(consumeToken("字符集"))
        );
        definition.addModifier(modifier);
        return done();
    }

    @Override
    protected Statement exprOn(ExprInfo exprInfo) throws AntlrException {
        push();
        expectType(ExprType.UPDATE);
        DdlStatement.ColumnModifier modifier =
                new DdlStatement.ColumnModifier(
                        DdlStatement.ColumnModifier.Type.ON_UPDATE
                );
        modifier.setExpression(
                parseColumnExpression("ON UPDATE值")
        );
        definition.addModifier(modifier);
        return done();
    }

    @Override
    protected Statement exprCheck(ExprInfo exprInfo)
            throws AntlrException {
        push();
        DdlStatement.ColumnModifier modifier =
                new DdlStatement.ColumnModifier(
                        DdlStatement.ColumnModifier.Type.CHECK
                );
        modifier.setExpression(
                parseColumnExpression("CHECK表达式")
        );
        modifier.setCheckEnforced(
                new DdlColumnReferenceExpr(this).parseCheckEnforced()
        );
        definition.addModifier(modifier);
        return done();
    }

    @Override
    protected Statement exprReferences(ExprInfo exprInfo)
            throws AntlrException {
        push();
        DdlStatement.ColumnModifier modifier =
                new DdlStatement.ColumnModifier(
                        DdlStatement.ColumnModifier.Type.REFERENCES
                );
        modifier.setReference(
                new DdlColumnReferenceExpr(this).parseReference()
        );
        definition.addModifier(modifier);
        return done();
    }

    @Override
    protected Statement exprUnSigned(ExprInfo exprInfo)
            throws AntlrException {
        push();
        definition.addModifier(
                new DdlStatement.ColumnModifier(
                        DdlStatement.ColumnModifier.Type.UNSIGNED
                )
        );
        return done();
    }

    @Override
    protected Statement exprZerofill(ExprInfo exprInfo)
            throws AntlrException {
        push();
        definition.addModifier(
                new DdlStatement.ColumnModifier(
                        DdlStatement.ColumnModifier.Type.ZEROFILL
                )
        );
        return done();
    }

    @Override
    protected Statement exprBinary(ExprInfo exprInfo)
            throws AntlrException {
        push();
        definition.addModifier(
                new DdlStatement.ColumnModifier(
                        DdlStatement.ColumnModifier.Type.BINARY
                )
        );
        return done();
    }

    @Override
    protected Statement exprGenerated(ExprInfo exprInfo)
            throws AntlrException {
        push();
        expectType(ExprType.ALWAYS);
        expectType(ExprType.AS);
        if (!isSymbol(ExprType.LBRACE)) {
            throw syntaxError(
                    "GENERATED ALWAYS AS之后需要括号表达式",
                    current()
            );
        }
        ExprInfo expressionStart = current();
        String expression = captureBalancedParentheses();
        DdlStatement.ColumnModifier modifier =
                new DdlStatement.ColumnModifier(
                        DdlStatement.ColumnModifier.Type.GENERATED
                );
        modifier.setExpression(
                parseExpressionFragment(
                        expression,
                        expressionStart
                )
        );
        if (consumeType(ExprType.VIRTUAL)) {
            modifier.setStorage("VIRTUAL");
        } else if (consumeType(ExprType.STORED)) {
            modifier.setStorage("STORED");
        }
        definition.addModifier(modifier);
        return done();
    }

    private Statement done() throws AntlrException {
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    protected Statement exprErr(ExprInfo exprInfo)
            throws AntlrException {
        throw syntaxError(
                "不支持的列修饰：" + exprInfo.getInfo(),
                exprInfo
        );
    }

    @Override
    public Statement nil() {
        return definition;
    }
}
