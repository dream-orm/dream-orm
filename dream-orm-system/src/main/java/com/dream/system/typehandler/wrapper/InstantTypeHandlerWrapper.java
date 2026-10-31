package com.dream.system.typehandler.wrapper;

import com.dream.system.typehandler.handler.InstantTypeHandler;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.util.TypeUtil;

import java.sql.Types;
import java.time.Instant;

public class InstantTypeHandlerWrapper implements TypeHandlerWrapper {
    @Override
    public TypeHandler<Instant> getTypeHandler() {
        return new InstantTypeHandler();
    }

    @Override
    public Integer[] typeCode() {
        return new Integer[]{
                TypeUtil.hash(Instant.class, Types.DATE),
                TypeUtil.hash(Instant.class, Types.NULL),
                TypeUtil.hash(Instant.class, Types.TIMESTAMP),
        };
    }

}
