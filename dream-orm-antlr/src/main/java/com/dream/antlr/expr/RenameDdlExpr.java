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
 * RENAME TABLE 语句解析器。
 *
 * <p>使用 {@code setExprTypes(...)} 确认 TABLE 关键字后解析一组或多组表名映射。</p>
 */
public final class RenameDdlExpr extends DdlSupportExpr {
    private DdlStatement statement;

    public RenameDdlExpr(
            ExprReader exprReader,
            MyFunctionFactory myFunctionFactory
    ) {
        super(exprReader, myFunctionFactory);
        setExprTypes(ExprType.RENAME);
    }

    RenameDdlExpr(DdlSupportExpr owner) {
        super(owner);
        setExprTypes(ExprType.RENAME);
    }

    @Override
    protected Statement exprRename(ExprInfo exprInfo)
            throws AntlrException {
        push();
        setExprTypes(ExprType.TABLE);
        return expr();
    }

    @Override
    protected Statement exprTable(ExprInfo exprInfo)
            throws AntlrException {
        push();
        DdlStatement ddl = new DdlStatement(
                DdlStatement.Kind.RENAME_TABLE
        );
        List<DdlStatement.RenameTable> renameTables =
                new ArrayList<>();
        while (true) {
            Statement oldName = parseName();
            expectType(ExprType.TO);
            Statement newName = parseName();
            renameTables.add(
                    new DdlStatement.RenameTable(oldName, newName)
            );
            if (!isSymbol(ExprType.COMMA)) {
                break;
            }
            consume();
            if (isEnd()) {
                throw syntaxError(
                        "RENAME TABLE表名对之后不能有尾随逗号",
                        current()
                );
            }
        }
        ddl.setRenameTables(renameTables);
        statement = ddl;
        setExprTypes(ExprType.NIL);
        return expr();
    }

    @Override
    public Statement nil() {
        return statement;
    }
}
