package com.dream.antlr.expr;

import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.smt.DdlStatement;
import com.dream.antlr.smt.Statement;

/**
 * CREATE INDEX 主体解析器。
 *
 * <p>依次解析索引名、算法、目标表、索引列清单和尾部索引选项。列清单与
 * 选项分别由 {@link DdlIndexColumnListExpr}、{@link IndexOptionsExpr} 处理，
 * 本类只维护 CREATE INDEX 自身的语法顺序。</p>
 */
final class CreateIndexDdlExpr extends DdlSupportExpr {
    private final DdlStatement statement;

    CreateIndexDdlExpr(
            DdlSupportExpr owner,
            DdlStatement statement
    ) {
        super(owner);
        this.statement = statement;
    }

    DdlStatement parse() throws AntlrException {
        expectType(ExprType.INDEX);
        if (consumeType(ExprType.IF)) {
            expectType(ExprType.NOT);
            expectType(ExprType.EXISTS);
            statement.setIfNotExists(true);
        }
        statement.setName(parseName());
        if (consumeType(ExprType.USING)) {
            IndexOptionsExpr.addUsing(
                    this,
                    statement.getTableOptions()
            );
        }
        expectType(ExprType.ON);
        statement.setTargetTable(parseName());
        statement.setIndexColumns(
                new DdlIndexColumnListExpr(this).parse()
        );
        new IndexOptionsExpr(
                this,
                statement.getTableOptions(),
                false
        ).expr();
        return statement;
    }

    @Override
    protected Statement nil() {
        return statement;
    }
}
