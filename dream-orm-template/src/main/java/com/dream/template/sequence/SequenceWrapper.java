package com.dream.template.sequence;

import com.dream.system.table.TableInfo;

/**
 * 可组合的主键序列包装接口。
 * 允许在基础 Sequence 外组合主键列声明、生成值回填以及批量语句的逐项处理。
 */
public interface SequenceWrapper extends Sequence {

    /**
     * 返回查询的字段
     *
     * @param tableInfo 主表详情
     * @return
     */
    default String[] columnNames(TableInfo tableInfo) {
        return new String[0];
    }
}
