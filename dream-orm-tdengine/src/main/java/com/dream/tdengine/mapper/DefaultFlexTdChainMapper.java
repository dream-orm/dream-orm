package com.dream.tdengine.mapper;

import com.dream.flex.def.ColumnDef;
import com.dream.flex.def.FunctionDef;
import com.dream.flex.def.TableDef;
import com.dream.flex.mapper.DefaultFlexMapper;
import com.dream.flex.mapper.FlexMapper;
import com.dream.system.core.session.Session;
import com.dream.tdengine.def.TdChainDeleteWhereDef;
import com.dream.tdengine.def.TdChainFromDef;
import com.dream.tdengine.def.TdChainInsertIntoColumnsDef;
import com.dream.tdengine.def.TdChainUpdateColumnDef;
import com.dream.tdengine.factory.TdChainFlexDeleteFactory;
import com.dream.tdengine.factory.TdChainFlexInsertFactory;
import com.dream.tdengine.factory.TdChainFlexQueryFactory;
import com.dream.tdengine.factory.TdChainFlexUpdateFactory;

/**
 * TDengine 链式 Mapper 默认实现。
 * 基于 {@link DefaultFlexMapper} 创建 TDengine 专用查询、插入、更新和删除链，
 * 所有操作最终仍通过当前 Session 编译并执行 SQL。
 */
public class DefaultFlexTdChainMapper implements FlexTdChainMapper {
    private FlexMapper flexMapper;

    public DefaultFlexTdChainMapper(Session session) {
        this.flexMapper = new DefaultFlexMapper(session);
    }

    @Override
    public TdChainFromDef select(ColumnDef... columnDefs) {
        return new TdChainFlexQueryFactory(flexMapper).newSelectDef().select(columnDefs);
    }

    @Override
    public TdChainFromDef select(boolean distinct, ColumnDef... columnDefs) {
        return new TdChainFlexQueryFactory(flexMapper).newSelectDef().select(distinct, columnDefs);
    }

    @Override
    public TdChainUpdateColumnDef update(TableDef tableDef) {
        return new TdChainFlexUpdateFactory(flexMapper).newUpdateTableDef().update(tableDef);
    }

    @Override
    public TdChainInsertIntoColumnsDef insertInto(String subTableName) {
        return new TdChainFlexInsertFactory(flexMapper).newInsertIntoTableDef().insertInto(FunctionDef.table(subTableName));
    }

    @Override
    public TdChainDeleteWhereDef delete(TableDef tableDef) {
        return new TdChainFlexDeleteFactory(flexMapper).newDeleteTableDef().delete(tableDef);
    }
}
