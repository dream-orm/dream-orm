package com.dream.system.config;

/**
 * SQL 编译阶段。
 * 区分待解析/注入状态与 AST 已编译完成状态；完成后 MethodInfo 可被多个执行请求复用。
 */
public enum Compile {
    ANTLR_COMPILE,
    ANTLR_COMPILED
}
