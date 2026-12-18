package com.dream.system.dialect;

import com.dream.antlr.smt.PackageStatement;
import com.dream.system.cache.CacheKey;
import com.dream.system.compile.CompileFactory;
import com.dream.system.config.Compile;
import com.dream.system.config.Configuration;
import com.dream.system.config.MappedStatement;
import com.dream.system.config.MethodInfo;
import com.dream.system.inject.factory.InjectFactory;
import com.dream.system.util.SystemUtil;
import com.dream.util.exception.DreamRunTimeException;

/**
 * 方言工厂骨架。
 * 为 MethodInfo 执行一次性的 SQL 解析和注入并标记编译完成，每次调用再委派 {@link #compileAntlr} 生成执行语句。
 */
public abstract class AbstractDialectFactory implements DialectFactory {

    @Override
    public MappedStatement compile(MethodInfo methodInfo, Object arg) throws Exception {
        // 编译和注入只做一次；volatile 保证 AST 安全发布
        if (Compile.ANTLR_COMPILED != methodInfo.getCompile()) {
            synchronized (methodInfo) {
                if (Compile.ANTLR_COMPILED != methodInfo.getCompile()) {
                    Configuration configuration = methodInfo.getConfiguration();
                    String sql = methodInfo.getSql();
                    try {
                        PackageStatement statement = methodInfo.getStatement();
                        if (statement == null) {
                            CompileFactory compileFactory = configuration.getCompileFactory();
                            statement = compileFactory.compile(sql);
                            methodInfo.setStatement(statement);
                        }
                        if (sql != null && !sql.isEmpty()) {
                            CacheKey methodKey = SystemUtil.cacheKey(sql, 5);
                            methodKey.update(methodInfo.getId());
                            methodInfo.setMethodKey(methodKey);
                        }
                        InjectFactory injectFactory = configuration.getInjectFactory();
                        injectFactory.inject(methodInfo);
                        methodInfo.setCompile(Compile.ANTLR_COMPILED);
                    } catch (Exception e) {
                        // SQL 编译异常的 message 已带 SQL 原文与 ^ 定位标记，不再重复拼接；
                        // 其他阶段（如注入）的异常则补上 SQL 便于定位。
                        String causeMsg = e.getMessage();
                        String context = "编译方法" + methodInfo.getId() + "失败";
                        if (causeMsg == null || !causeMsg.contains("\nsql:")) {
                            context += "\nsql:" + sql;
                        }
                        throw DreamRunTimeException.of(context, e);
                    }
                }
            }
        }
        if (Compile.ANTLR_COMPILED == methodInfo.getCompile()) {
            return compileAntlr(methodInfo, arg);
        }
        return null;
    }

    protected abstract MappedStatement compileAntlr(MethodInfo methodInfo, Object arg) throws Exception;

}
