package com.dream.system.compile;

import com.dream.antlr.expr.PackageExpr;
import com.dream.antlr.expr.SqlExpr;
import com.dream.antlr.factory.MyFunctionFactory;
import com.dream.antlr.read.ExprReader;
import com.dream.antlr.smt.PackageStatement;

/**
 * 默认 SQL 编译工厂。
 * 使用 ExprReader 和 PackageExpr 将原始 SQL 解析为 PackageStatement；方言翻译、参数绑定和注入随后由方言工厂完成。
 */
public class DefaultCompileFactory implements CompileFactory {
    private MyFunctionFactory myFunctionFactory;

    public void setMyFunctionFactory(MyFunctionFactory myFunctionFactory) {
        this.myFunctionFactory = myFunctionFactory;
    }

    @Override
    public PackageStatement compile(String sql) throws Exception {
        ExprReader exprReader = new ExprReader(sql);
        SqlExpr sqlExpr = new PackageExpr(exprReader, myFunctionFactory);
        // 底层 exprErr 抛出的 AntlrException 已携带 SQL 原文与 ^ 定位标记，直接透传保留完整信息
        return (PackageStatement) sqlExpr.expr();
    }
}
