package com.dream.tdengine.mapper;

/**
 * TDengine 实体与链式 SQL Mapper 接口。
 * 除通用链式查询、更新、插入和删除外，还提供实体对象到子表及标签的自动映射插入能力。
 */
public interface FlexTdMapper extends FlexTdChainMapper {
    int insert(String subTableName, Object entity);
}
