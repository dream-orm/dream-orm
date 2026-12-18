package com.dream.system.typehandler.factory;

import com.dream.system.typehandler.TypeHandlerNotFoundException;
import com.dream.system.typehandler.handler.EnumTypeHandler;
import com.dream.system.typehandler.handler.TypeHandler;
import com.dream.system.typehandler.util.TypeUtil;
import com.dream.system.typehandler.wrapper.*;
import com.dream.util.common.ObjectUtil;

import java.sql.Types;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;


/**
 * 默认 JDBC 类型处理器工厂。
 * 注册内置 Java 类型与 JDBC 类型组合，并负责精确匹配和 NULL 类型兜底查找。
 */
public class DefaultTypeHandlerFactory implements TypeHandlerFactory {
    private final Map<Class, TypeHandler> enumTypeHandlerMap =
            new ConcurrentHashMap<>();
    protected Map<Integer, TypeHandler> typeHandlerMap =
            new ConcurrentHashMap<>(4);

    public DefaultTypeHandlerFactory() {
        wrappers(getTypeHandlerWrappers());
    }

    protected void wrappers(TypeHandlerWrapper... typeHandlerWrappers) {
        if (!ObjectUtil.isNull(typeHandlerWrappers)) {
            for (TypeHandlerWrapper typeHandlerWrapper : typeHandlerWrappers) {
                TypeHandler typeHandler = typeHandlerWrapper.getTypeHandler();
                if (typeHandler != null) {
                    typeHandler = wrapper(typeHandler);
                    Integer[] typeCode = typeHandlerWrapper.typeCode();
                    if (!ObjectUtil.isNull(typeCode)) {
                        for (int typeHandlerCode : typeCode) {
                            typeHandlerMap.put(typeHandlerCode, typeHandler);
                        }
                    }
                }
            }
        }
    }

    @Override
    public TypeHandler getTypeHandler(Class javaType, int jdbcType) throws TypeHandlerNotFoundException {
        TypeHandler typeHandler = getTypeHandler(TypeUtil.hash(javaType, jdbcType));
        if (typeHandler == null) {
            return getNoneTypeHandler(javaType, jdbcType);
        } else {
            return typeHandler;
        }
    }

    protected TypeHandler getTypeHandler(int typeCode) {
        TypeHandler typeHandler = typeHandlerMap.get(typeCode);
        return typeHandler;
    }

    protected TypeHandlerWrapper[] getTypeHandlerWrappers() {
        return new TypeHandlerWrapper[]{
                new BigDecimalTypeHandlerWrapper(),
                new BlobInputStreamTypeHandlerWrapper(),
                new BlobTypeHandlerWrapper(),
                new BoxedByteArrayTypeHandlerWrapper(),
                new BooleanTypeHandlerWrapper(),
                new ByteTypeHandlerWrapper(),
                new CharacterTypeHandlerWrapper(),
                new BigIntegerTypeHandlerWrapper(),
                new ClobTypeHandlerWrapper(),
                new NClobTypeHandlerWrapper(),
                new SqlDateTypeHandlerWrapper(),
                new UtilDateTypeHandlerWrapper(),
                new DoubleTypeHandlerWrapper(),
                new FloatTypeHandlerWrapper(),
                new IntegerTypeHandlerWrapper(),
                new LongTypeHandlerWrapper(),
                new ShortTypeHandlerWrapper(),
                new StringTypeHandlerWrapper(),
                new TimeStampTypeHandlerWrapper(),
                new TimeTypeHandlerWrapper(),
                new StringArrayTypeHandlerWrapper(),
                new LongArrayTypeHandlerWrapper(),
                new LocalDateTypeHandlerWrapper(),
                new LocalDateTimeTypeHandlerWrapper(),
                new LocalTimeTypeHandlerWrapper(),
                new InstantTypeHandlerWrapper(),
                new OffsetDateTimeTypeHandlerWrapper(),
                new ZonedDateTimeTypeHandlerWrapper(),
                new OffsetTimeTypeHandlerWrapper(),
                new UUIDTypeHandlerWrapper(),
                new YearMonthTypeHandlerWrapper(),
                new ObjectTypeHandlerWrapper()
        };
    }

    protected TypeHandler wrapper(TypeHandler typeHandler) {
        return typeHandler;
    }

    protected TypeHandler getNoneTypeHandler(Class javaType, int jdbcType) throws TypeHandlerNotFoundException {
        TypeHandler typeHandler = getTypeHandler(TypeUtil.hash(javaType, Types.NULL));
        if (typeHandler == null) {
            if (javaType.isEnum()) {
                return enumTypeHandlerMap.computeIfAbsent(
                        javaType,
                        type -> new EnumTypeHandler(type)
                );
            }
            throw new TypeHandlerNotFoundException("类型选择器未找到,javaType '" + javaType.getTypeName() + "',jdbcType '" + TypeUtil.getTypeName(jdbcType) + "'");
        }
        return typeHandler;
    }
}
