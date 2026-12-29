package com.dream.tdengine.def;

import com.dream.system.config.Page;

import java.util.List;

/**
 * TDengine 链式查询的执行契约。
 * 提供单条、列表和分页三种结果读取方式，具体查询由关联的 FlexMapper 执行。
 */
public interface TdChainQuery {
    <T> T one(Class<T> type);

    <T> List<T> list(Class<T> type);

    <T> Page<T> page(Class<T> type, Page page);
}
