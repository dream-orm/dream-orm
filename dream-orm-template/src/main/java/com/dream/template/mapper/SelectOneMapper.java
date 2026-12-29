package com.dream.template.mapper;

import com.dream.system.core.session.Session;
import com.dream.util.common.NonCollection;

import java.util.Collection;

/**
 * 条件单条查询操作，复用列表查询 SQL，并通过 NonCollection 结果类型承载单个返回对象。
 */
public class SelectOneMapper extends SelectListMapper {
    public SelectOneMapper(Session session) {
        super(session);
    }

    @Override
    protected Class<? extends Collection> getRowType() {
        return NonCollection.class;
    }
}
