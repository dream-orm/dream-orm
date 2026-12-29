package com.dream.antlr.factory;

import com.dream.antlr.smt.MyFunctionStatement;

/**
 * 普通 SQL 函数 AST 构建接口。
 * 解析器遇到函数调用时委托该工厂创建函数节点，扩展模块可返回能表达特殊方言语法的子类。
 */
public interface MyFunctionFactory {
    /**
     * 根据方法名创建自定义的抽象树
     *
     * @param function 方法名
     * @return 自定义的抽象树
     */
    MyFunctionStatement create(String function);
}
