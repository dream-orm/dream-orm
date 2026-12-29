package com.dream.template.mapper;

import com.dream.system.config.Configuration;
import com.dream.system.core.session.Session;
import com.dream.system.table.TableInfo;


/**
 * 按主键删除单条记录的操作。
 */
public class DeleteByIdMapper extends DeleteMapper {
    public DeleteByIdMapper(Session session) {
        super(session);
    }

    @Override
    protected String getOther(Configuration configuration, TableInfo tableInfo, Object arg) {
        return super.getIdWhere(tableInfo);
    }
}
