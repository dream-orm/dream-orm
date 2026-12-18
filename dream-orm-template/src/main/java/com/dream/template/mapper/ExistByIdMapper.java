package com.dream.template.mapper;

import com.dream.system.core.session.Session;


/**
 * 按主键判断记录是否存在的操作。
 */
public class ExistByIdMapper extends SelectByIdMapper {
    public ExistByIdMapper(Session session) {
        super(session);
    }

    @Override
    protected Class<?> getColType(Class type) {
        return Integer.class;
    }

    @Override
    protected String getSelectColumn(Class<?> type) {
        return "1";
    }
}
