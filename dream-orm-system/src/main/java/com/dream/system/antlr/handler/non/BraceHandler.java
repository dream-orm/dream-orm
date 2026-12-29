package com.dream.system.antlr.handler.non;

import com.dream.antlr.config.Assist;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.handler.AbstractHandler;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.smt.BraceStatement;
import com.dream.antlr.smt.Statement;
import com.dream.antlr.smt.SymbolStatement;
import com.dream.antlr.sql.ToSQL;
import com.dream.antlr.util.ExprUtil;

import java.util.List;

/**
 * 动态括号表达式处理器。
 * 在内部 Invoker 完成展开后重新渲染括号内容；内容为空时删除整个括号，避免产生空 {@code ()}。
 */
public class BraceHandler extends AbstractHandler {

    @Override
    protected Statement handlerBefore(Statement statement, Assist assist, ToSQL toSQL, List<Invoker> invokerList, int life) throws AntlrException {
        BraceStatement braceStatement = (BraceStatement) statement;
        String val = toSQL.toStr(braceStatement.getStatement(), assist, invokerList);
        if (ExprUtil.isEmpty(val)) {
            return null;
        }
        return new SymbolStatement.LetterStatement("(" + val + ")");
    }

    @Override
    protected boolean interest(Statement statement, Assist assist) {
        return statement instanceof BraceStatement;
    }
}
