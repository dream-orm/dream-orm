package com.dream.antlr.smt;

import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;

/**
 * SQL 编译包的根 AST。
 * 保存完整语句或多语句结构、结尾分号标记以及按类型索引的编译元数据，是方言翻译和注入处理的总入口。
 */
public class PackageStatement extends Statement {
    private Map<Class, Object> infoMap = new ConcurrentHashMap<>(4);
    private Statement statement;
    private boolean semicolon = false;

    public Statement getStatement() {
        return statement;
    }

    public void setStatement(Statement statement) {
        this.statement = statement;
    }

    public <T> void setValue(Class<T> type, T value) {
        infoMap.put(type, value);
    }

    public <T> T getValue(Class<T> type) {
        return (T) infoMap.get(type);
    }

    public boolean isSemicolon() {
        return semicolon;
    }

    public void setSemicolon(boolean semicolon) {
        this.semicolon = semicolon;
    }

    @Override
    protected Boolean isNeedInnerCache() {
        return isNeedInnerCache(statement);
    }

    @Override
    public PackageStatement clone() {
        PackageStatement packageStatement = (PackageStatement) super.clone();
        packageStatement.infoMap = new ConcurrentHashMap<>(4);
        packageStatement.infoMap.putAll(infoMap);
        packageStatement.setStatement(clone(statement));
        packageStatement.setSemicolon(semicolon);
        return packageStatement;
    }
}
