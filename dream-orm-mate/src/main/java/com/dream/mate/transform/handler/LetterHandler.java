package com.dream.mate.transform.handler;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.SymbolStatement;
import com.dream.antlr.sql.ToSQL;
import com.dream.mate.transform.invoker.TransformInvoker;

import java.util.List;

/**
 * 普通标识符处理器。
 * 当字段名命中受限关键字集合时，将其改写为带数据库引用标记的标识符，避免 SQL 解析歧义。
 */
public class LetterHandler extends AbstractHandler {
    private TransformInvoker transformInvoker;

    public LetterHandler(TransformInvoker transformInvoker) {
        this.transformInvoker = transformInvoker;
    }

    @Override
    protected Statement handlerBefore(Statement statement, Assist assist, ToSQL toSQL, List<Invoker> invokerList, int life) throws AntlrException {
        SymbolStatement.LetterStatement letterStatement = (SymbolStatement.LetterStatement) statement;
        String column = letterStatement.getValue();
        if (transformInvoker.intercept(column, invokerList)) {
            SymbolStatement.SingleMarkStatement singleMarkStatement = new SymbolStatement.SingleMarkStatement(column);
            letterStatement.setActualStatement(singleMarkStatement);
            return singleMarkStatement;
        }
        return statement;
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof SymbolStatement.LetterStatement;
    }
}
