package com.dream.antlr.expr;

import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

/**
 * ALTER TABLE 单个动作解析器。
 *
 * <p>使用 {@code setExprTypes(...)} 分发列、约束、索引、字符集和分区维护
 * 动作，并处理 ALTER COLUMN 的子状态。</p>
 */
public final class AlterActionExpr extends DdlSupportExpr {
    private Statement alterColumnName;

    public AlterActionExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        init();
    }

    AlterActionExpr(DdlSupportExpr owner) {
        super(owner);
        init();
    }

    private void init() {
        setExprTypes(
                ExprType.ALTER,
                ExprType.ADD,
                ExprType.DROP,
                ExprType.TRUNCATE,
                ExprType.REORGANIZE,
                ExprType.CONVERT,
                ExprType.MODIFY,
                ExprType.CHANGE,
                ExprType.RENAME
        );
    }

    @Override
    protected Statement exprAlter(ExprInfo exprInfo)
            throws AntlrException {
        push();
        if (consumeType(ExprType.INDEX)
                || consumeType(ExprType.KEY)) {
            DdlStatement.AlterAction action =
                    new DdlStatement.AlterAction(
                            DdlStatement.AlterAction.Type.ALTER_INDEX_VISIBILITY
                    );
            action.setName(parseName());
            if (consumeType(ExprType.VISIBLE)) {
                action.setVisibility("VISIBLE");
            } else if (consumeType(ExprType.INVISIBLE)) {
                action.setVisibility("INVISIBLE");
            } else {
                throw syntaxError(
                        "ALTER INDEX之后需要VISIBLE或INVISIBLE",
                        current()
                );
            }
            return action;
        }
        consumeType(ExprType.COLUMN);
        alterColumnName = parseName();
        setExprTypes(ExprType.SET, ExprType.DROP);
        return expr();
    }

    @Override
    protected Statement exprSet(ExprInfo exprInfo) throws AntlrException {
        push();
        expectType(ExprType.DEFAULT);
        DdlStatement.AlterAction action =
                new DdlStatement.AlterAction(
                        DdlStatement.AlterAction.Type.ALTER_SET_DEFAULT
                );
        action.setName(alterColumnName);
        action.setDefaultValue(
                parseColumnExpression("DEFAULT值")
        );
        return action;
    }

    @Override
    protected Statement exprAdd(ExprInfo exprInfo) throws AntlrException {
        push();
        if (consumeType(ExprType.PARTITION)) {
            DdlStatement.AlterAction action =
                    new DdlStatement.AlterAction(
                            DdlStatement.AlterAction.Type.ADD_PARTITION
                    );
            action.setPartitions(
                    new DdlPartitionDefinitionExpr(this)
                            .parseDefinitions()
            );
            return action;
        }
        consumeType(ExprType.COLUMN);
        if (TableConstraintExpr.isStart(this)) {
            DdlStatement.AlterAction action =
                    new DdlStatement.AlterAction(
                            DdlStatement.AlterAction.Type.ADD_CONSTRAINT
                    );
            action.setConstraint(
                    (DdlStatement.TableConstraint)
                            new TableConstraintExpr(this).expr()
            );
            return action;
        }
        DdlStatement.AlterAction action =
                new DdlStatement.AlterAction(
                        DdlStatement.AlterAction.Type.ADD_COLUMN
                );
        action.setColumn(new ColumnDefinitionExpr(this, true).parse());
        action.setPosition(
                (DdlStatement.ColumnPosition)
                        new ColumnPositionExpr(this).expr()
        );
        return action;
    }

    @Override
    protected Statement exprDrop(ExprInfo exprInfo) throws AntlrException {
        if (alterColumnName != null) {
            push();
            expectType(ExprType.DEFAULT);
            DdlStatement.AlterAction action =
                    new DdlStatement.AlterAction(
                            DdlStatement.AlterAction.Type.ALTER_DROP_DEFAULT
                    );
            action.setName(alterColumnName);
            return action;
        }
        push();
        if (consumeType(ExprType.PARTITION)) {
            DdlStatement.AlterAction action =
                    new DdlStatement.AlterAction(
                            DdlStatement.AlterAction.Type.DROP_PARTITION
                    );
            action.setNames(
                    new DdlPartitionDefinitionExpr(this)
                            .parsePartitionNameList()
            );
            return action;
        }
        if (consumeType(ExprType.PRIMARY)) {
            expectType(ExprType.KEY);
            return new DdlStatement.AlterAction(
                    DdlStatement.AlterAction.Type.DROP_PRIMARY_KEY
            );
        }
        if (consumeType(ExprType.FOREIGN)) {
            expectType(ExprType.KEY);
            DdlStatement.AlterAction action =
                    new DdlStatement.AlterAction(
                            DdlStatement.AlterAction.Type.DROP_FOREIGN_KEY
                    );
            action.setName(parseName());
            return action;
        }
        if (consumeType(ExprType.CONSTRAINT)) {
            DdlStatement.AlterAction action =
                    new DdlStatement.AlterAction(
                            DdlStatement.AlterAction.Type.DROP_CONSTRAINT
                    );
            action.setName(parseName());
            return action;
        }
        if (consumeType(ExprType.INDEX)
                || consumeType(ExprType.KEY)) {
            DdlStatement.AlterAction action =
                    new DdlStatement.AlterAction(
                            DdlStatement.AlterAction.Type.DROP_INDEX
                    );
            action.setName(parseName());
            return action;
        }
        consumeType(ExprType.COLUMN);
        DdlStatement.AlterAction action =
                new DdlStatement.AlterAction(
                        DdlStatement.AlterAction.Type.DROP_COLUMN
                );
        action.setName(parseName());
        return action;
    }

    @Override
    protected Statement exprTruncate(ExprInfo exprInfo)
            throws AntlrException {
        push();
        if (!consumeType(ExprType.PARTITION)) {
            throw syntaxError(
                    "ALTER TABLE TRUNCATE之后仅支持PARTITION",
                    current()
            );
        }
        DdlStatement.AlterAction action =
                new DdlStatement.AlterAction(
                        DdlStatement.AlterAction.Type.TRUNCATE_PARTITION
                );
        action.setNames(
                new DdlPartitionDefinitionExpr(this)
                        .parsePartitionNameList()
        );
        return action;
    }

    @Override
    protected Statement exprReorganize(ExprInfo exprInfo)
            throws AntlrException {
        push();
        if (!consumeType(ExprType.PARTITION)) {
            throw syntaxError(
                    "REORGANIZE之后需要PARTITION",
                    current()
            );
        }
        DdlStatement.AlterAction action =
                new DdlStatement.AlterAction(
                        DdlStatement.AlterAction.Type.REORGANIZE_PARTITION
                );
        action.setNames(
                new DdlPartitionDefinitionExpr(this)
                        .parsePartitionNameListUntil(ExprType.INTO)
        );
        expectType(ExprType.INTO);
        action.setPartitions(
                new DdlPartitionDefinitionExpr(this)
                        .parseDefinitions()
        );
        return action;
    }

    @Override
    protected Statement exprConvert(ExprInfo exprInfo)
            throws AntlrException {
        push();
        expectType(ExprType.TO);
        expectType(ExprType.CHARACTER);
        expectType(ExprType.SET);
        DdlStatement.AlterAction action =
                new DdlStatement.AlterAction(
                        DdlStatement.AlterAction.Type.CONVERT_CHARSET
                );
        action.setCharacterSet(
                upper(consumeToken("字符集"))
        );
        if (consumeType(ExprType.COLLATE)) {
            action.setCollation(
                    upper(consumeToken("排序规则"))
            );
        }
        return action;
    }

    @Override
    protected Statement exprModify(ExprInfo exprInfo)
            throws AntlrException {
        push();
        consumeType(ExprType.COLUMN);
        DdlStatement.AlterAction action =
                new DdlStatement.AlterAction(
                        DdlStatement.AlterAction.Type.MODIFY_COLUMN
                );
        action.setColumn(new ColumnDefinitionExpr(this, true).parse());
        action.setPosition(
                (DdlStatement.ColumnPosition)
                        new ColumnPositionExpr(this).expr()
        );
        return action;
    }

    @Override
    protected Statement exprChange(ExprInfo exprInfo)
            throws AntlrException {
        push();
        consumeType(ExprType.COLUMN);
        DdlStatement.AlterAction action =
                new DdlStatement.AlterAction(
                        DdlStatement.AlterAction.Type.CHANGE_COLUMN
                );
        action.setName(parseName());
        action.setColumn(new ColumnDefinitionExpr(this, true).parse());
        action.setPosition(
                (DdlStatement.ColumnPosition)
                        new ColumnPositionExpr(this).expr()
        );
        return action;
    }

    @Override
    protected Statement exprRename(ExprInfo exprInfo)
            throws AntlrException {
        push();
        if (consumeType(ExprType.INDEX)) {
            DdlStatement.AlterAction action =
                    new DdlStatement.AlterAction(
                            DdlStatement.AlterAction.Type.RENAME_INDEX
                    );
            action.setName(parseName());
            expectType(ExprType.TO);
            action.setNewName(parseName());
            return action;
        }
        if (consumeType(ExprType.COLUMN)) {
            DdlStatement.AlterAction action =
                    new DdlStatement.AlterAction(
                            DdlStatement.AlterAction.Type.RENAME_COLUMN
                    );
            action.setName(parseName());
            expectType(ExprType.TO);
            action.setNewName(parseName());
            return action;
        }
        consumeType(ExprType.TO);
        consumeType(ExprType.AS);
        DdlStatement.AlterAction action =
                new DdlStatement.AlterAction(
                        DdlStatement.AlterAction.Type.RENAME_TABLE
                );
        action.setNewName(parseName());
        return action;
    }

    @Override
    protected Statement exprErr(ExprInfo exprInfo)
            throws AntlrException {
        throw syntaxError(
                "不支持的ALTER TABLE操作",
                exprInfo
        );
    }

    @Override
    public Statement nil() {
        return null;
    }
}
