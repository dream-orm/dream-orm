package com.dream.system.typehandler.util;

import com.dream.util.reflect.ReflectUtil;

import java.lang.reflect.Field;
import java.sql.Types;
import java.util.Collections;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * JDBC 类型编码辅助工具。
 * 启动时反射建立 {@link Types} 常量值到名称的索引，并生成 Java 类型与 JDBC 类型组合的 TypeHandler 注册键。
 */
public class TypeUtil {
    private static final Map<Integer, String> TYPE_NAME_MAP;
    private static final Map<TypeKey, Integer> TYPE_CODE_MAP =
            new ConcurrentHashMap<>();
    private static final AtomicInteger NEXT_TYPE_CODE =
            new AtomicInteger(1);

    static {
        Map<Integer, String> typeMap = new HashMap<>(4);
        List<Field> fieldList = ReflectUtil.findField(Types.class);
        for (int index = 0; index < fieldList.size(); index++) {
            Field field = fieldList.get(index);
            try {
                Object value = field.get(null);
                if (value != null && ReflectUtil.castClass(value.getClass()) == Integer.class) {
                    typeMap.put((Integer) value, field.getName());
                }
            } catch (IllegalAccessException e) {
                throw new RuntimeException(e);
            }
        }
        TYPE_NAME_MAP = Collections.unmodifiableMap(typeMap);
    }

    public static String getTypeName(int jdbcType) {
        return TYPE_NAME_MAP.get(jdbcType);
    }

    /**
     * 为 Java/JDBC 类型组合分配进程内唯一编码。
     *
     * <p>早期实现直接返回两个对象组合后的哈希值，存在不同组合碰撞后
     * 静默选中错误 TypeHandler 的风险。这里保留 Integer 编码接口，
     * 但通过精确复合键分配唯一值，彻底消除碰撞。</p>
     */
    public static int hash(Class javaType, int jdbcType) {
        return TYPE_CODE_MAP.computeIfAbsent(
                new TypeKey(javaType, jdbcType),
                key -> NEXT_TYPE_CODE.getAndIncrement()
        );
    }

    /**
     * 可精确比较的 Java/JDBC 类型复合键。
     */
    private static final class TypeKey {
        private final Class javaType;
        private final int jdbcType;

        private TypeKey(Class javaType, int jdbcType) {
            this.javaType = javaType;
            this.jdbcType = jdbcType;
        }

        @Override
        public boolean equals(Object object) {
            if (this == object) {
                return true;
            }
            if (!(object instanceof TypeKey)) {
                return false;
            }
            TypeKey typeKey = (TypeKey) object;
            return javaType == typeKey.javaType
                    && jdbcType == typeKey.jdbcType;
        }

        @Override
        public int hashCode() {
            return 31 * System.identityHashCode(javaType) + jdbcType;
        }
    }
}
