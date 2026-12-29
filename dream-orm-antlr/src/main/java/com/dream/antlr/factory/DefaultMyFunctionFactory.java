package com.dream.antlr.factory;

import com.dream.antlr.smt.DefaultMyFunctionStatement;
import com.dream.antlr.smt.MyFunctionStatement;

/**
 * 默认普通 SQL 函数 AST 工厂。
 * 把未注册专有实现的函数名包装为可渲染的 {@link DefaultMyFunctionStatement}。
 */
public class DefaultMyFunctionFactory implements MyFunctionFactory {
    @Override
    public MyFunctionStatement create(String function) {
        return new DefaultMyFunctionStatement(function);
    }
}
