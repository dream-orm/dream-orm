package com.dream.template.mapper;

import com.dream.antlr.util.AntlrUtil;
import com.dream.system.antlr.invoker.RemoveNullInvoker;
import com.dream.system.core.session.Session;

import java.util.List;

/**
 * 按主键更新实体非空字段的 Mapper 操作，通过 @rm_null 消除值为 null 的 SET 项。
 */
public class UpdateNonNullByIdMapper extends UpdateByIdMapper {
    public UpdateNonNullByIdMapper(Session session) {
        super(session);
    }

    @Override
    protected String getUpdateParam(List<String> setList) {
        return AntlrUtil.invokerSQL(RemoveNullInvoker.FUNCTION, super.getUpdateParam(setList));
    }
}
