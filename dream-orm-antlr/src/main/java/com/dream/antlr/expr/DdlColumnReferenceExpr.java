package com.dream.antlr.expr;

import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

/**
 * DDL 引用、外键动作与 CHECK 强制状态解析器。
 *
 * <p>集中处理 {@code REFERENCES target(columns)}、{@code ON DELETE/UPDATE}
 * 引用动作以及 {@code [NOT] ENFORCED}，供列修饰和表级约束共同使用。</p>
 */
public final class DdlColumnReferenceExpr extends DdlSupportExpr {

    public DdlColumnReferenceExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
    }

    DdlColumnReferenceExpr(DdlSupportExpr owner) {
        super(owner);
    }

    public DdlStatement.ColumnReference parseReference()
            throws AntlrException {
        ensureCurrentToken();
        DdlStatement.ColumnReference reference =
                new DdlStatement.ColumnReference(
                        parseName(),
                        new DdlIndexColumnListExpr(this).parse()
                );
        while (isType(ExprType.ON)) {
            consume();
            if (consumeType(ExprType.DELETE)) {
                reference.setOnDelete(parseReferenceAction());
            } else if (consumeType(ExprType.UPDATE)) {
                reference.setOnUpdate(parseReferenceAction());
            } else {
                throw syntaxError(
                        "REFERENCES ON之后需要DELETE或UPDATE",
                        current()
                );
            }
        }
        return reference;
    }

    public void parseForeignKeyActions(
            DdlStatement.TableConstraint constraint
    )
            throws AntlrException {
        ensureCurrentToken();
        while (isType(ExprType.ON)) {
            consume();
            String target;
            if (consumeType(ExprType.DELETE)) {
                target = "DELETE";
            } else if (consumeType(ExprType.UPDATE)) {
                target = "UPDATE";
            } else {
                throw syntaxError(
                        "FOREIGN KEY ON之后需要DELETE或UPDATE",
                        current()
                );
            }
            String action = parseReferenceAction();
            if ("DELETE".equals(target)) {
                constraint.setOnDelete(action);
            } else {
                constraint.setOnUpdate(action);
            }
        }
    }

    public Boolean parseCheckEnforced() throws AntlrException {
        ensureCurrentToken();
        if (consumeType(ExprType.ENFORCED)) {
            return Boolean.TRUE;
        }
        if (consumeType(ExprType.NOT)) {
            expectType(ExprType.ENFORCED);
            return Boolean.FALSE;
        }
        return null;
    }

    private String parseReferenceAction() throws AntlrException {
        if (consumeType(ExprType.CASCADE)) {
            return "CASCADE";
        }
        if (consumeType(ExprType.RESTRICT)) {
            return "RESTRICT";
        }
        if (consumeType(ExprType.SET)) {
            if (consumeType(ExprType.NULL)) {
                return "SET NULL";
            }
            if (consumeType(ExprType.DEFAULT)) {
                return "SET DEFAULT";
            }
            throw syntaxError(
                    "SET之后需要NULL或DEFAULT",
                    current()
            );
        }
        if (consumeType(ExprType.NO)) {
            expectType(ExprType.ACTION);
            return "NO ACTION";
        }
        throw syntaxError("不支持的引用动作", current());
    }

    @Override
    protected Statement nil() {
        return null;
    }
}
