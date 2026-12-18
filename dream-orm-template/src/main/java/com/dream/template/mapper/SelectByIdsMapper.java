package com.dream.template.mapper;

import com.dream.system.config.Configuration;
import com.dream.system.core.session.Session;
import com.dream.system.table.TableInfo;

import java.util.Collection;
import java.util.List;

/**
 * 按主键集合批量查询记录的 Mapper 操作，生成 IN 条件并映射为结果集合。
 */
public class SelectByIdsMapper extends SelectMapper {

    public SelectByIdsMapper(Session session) {
        super(session);
    }

    @Override
    protected String getOther(Configuration configuration, TableInfo tableInfo, Class<?> type, Object arg) {
        return super.getIdsWhere(tableInfo);
    }

    @Override
    protected Class<? extends Collection> getRowType() {
        return List.class;
    }

}
