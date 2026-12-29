package com.dream.template.mapper;

import com.dream.system.core.session.Session;
import com.dream.system.table.factory.TableFactory;
import com.dream.util.common.NonCollection;

import java.util.Collection;

/**
 * 条件计数操作，将查询投影替换为 COUNT 并返回统计值。
 */
public class SelectCountMapper extends SelectListMapper {

    public SelectCountMapper(Session session) {
        super(session);
    }

    @Override
    protected String getSelectColumn(Class<?> type) {
        return "count(*)";
    }

    @Override
    protected Class<? extends Collection> getRowType() {
        return NonCollection.class;
    }

    @Override
    protected Class<?> getColType(Class type) {
        return Integer.class;
    }

    @Override
    protected String getOrderSql(Class type, String tableName, TableFactory tableFactory) {
        return "";
    }
}
