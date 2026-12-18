package com.dream.antlr.smt;

import com.dream.antlr.config.Assist;
import com.dream.antlr.config.ExprInfo;
import com.dream.antlr.config.ExprType;
import com.dream.antlr.exception.AntlrException;
import com.dream.antlr.expr.CompareExpr;
import com.dream.antlr.expr.HelperExpr;
import com.dream.antlr.expr.ListColumnExpr;
import com.dream.antlr.invoker.Invoker;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.sql.ToSQL;

import java.util.List;

/**
 * 可扩展 SQL 函数 AST 基类。
 * 为数据库专用函数提供自定义渲染入口，并默认按表达式列表解析函数参数，供方言构建扩展函数节点。
 */
public abstract class MyFunctionStatement extends FunctionStatement {

    @Override
    public final int getNameId() {
        return MyFunctionStatement.class.getSimpleName().hashCode();
    }

    public abstract String toString(ToSQL toSQL, Assist assist, List<Invoker> invokerList) throws AntlrException;

    public HelperExpr.Helper getHelper(ExprReader exprReader) {
        return () -> new ListColumnExpr(exprReader, () -> new CompareExpr(exprReader, null), new ExprInfo(ExprType.COMMA, ","), null);
    }
}
