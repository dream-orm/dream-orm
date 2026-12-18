package com.dream.system.compile;

import com.dream.antlr.smt.PackageStatement;

/**
 * SQL 编译工厂。
 * 将 SQL 文本解析为 PackageStatement 抽象树，供方言工厂在后续阶段完成翻译和参数绑定。
 */
public interface CompileFactory {

    /**
     * 编译SQL为对应的抽象树
     *
     * @param sql
     * @return
     * @throws Exception
     */
    PackageStatement compile(String sql) throws Exception;
}
