package com.dream.template.sequence;

import com.dream.system.config.MappedStatement;
import com.dream.system.table.TableInfo;

/**
 * 数据库自增主键策略。
 * 仅声明目标表使用自增主键；JDBC 生成键的声明与回填由 FetchKeySequence 包装器完成。
 */
public class AutoIncrementSequence implements Sequence {
    @Override
    public boolean isAutoIncrement(TableInfo tableInfo) {
        return true;
    }

    @Override
    public void sequence(TableInfo tableInfo, MappedStatement mappedStatement, Object result) {

    }
}
