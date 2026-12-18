package com.dream.mate.share.strategy;

import com.dream.system.config.MappedStatement;

/**
 * 数据源分片策略。
 * 根据一次编译后的 Mapper 调用决定是否切换数据源，返回 null 表示沿用当前路由。
 */
public interface ShardStrategy {
    /**
     * 数据源分片
     *
     * @param mappedStatement 编译后的接口方法详尽信息
     * @return 分片的数据源名称
     */
    String strategy(MappedStatement mappedStatement);
}
