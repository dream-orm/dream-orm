package com.dream.template.mapper;

import com.dream.system.config.Configuration;
import com.dream.system.core.session.Session;
import com.dream.system.table.TableInfo;


/**
 * 按主键更新记录的 Mapper 操作，仅生成非主键字段的 SET 子句。
 */
public class UpdateByIdMapper extends UpdateMapper {
    public UpdateByIdMapper(Session session) {
        super(session);
    }

    @Override
    protected String getOther(Configuration configuration, TableInfo tableInfo, Object arg) {
        return super.getIdWhere(tableInfo);
    }
}
