package com.dream.flex.def;

import com.dream.antlr.smt.Statement;

/**
 * Flex 排序项。
 * 封装排序表达式及 ASC/DESC 方向，供 ORDER BY 和聚合函数内部排序使用。
 */
public class SortDef {
    private Statement statement;

    protected SortDef(Statement statement) {
        this.statement = statement;
    }

    public Statement getStatement() {
        return this.statement;
    }

}
