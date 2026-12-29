package com.dream.mate.share.holder;

import java.util.function.Supplier;

/**
 * 当前线程的数据源路由名称持有器。
 * 支持直接设置和嵌套作用域恢复，供分片监听器、显式数据源切换及 Mapper 执行流程共享路由上下文。
 */
public final class DataSourceHolder {

    private static final ThreadLocal<String> LOOKUP_KEY_HOLDER = new ThreadLocal<>();

    private DataSourceHolder() {
    }

    public static String get() {
        return LOOKUP_KEY_HOLDER.get();
    }


    public static void set(String dataSourceName) {
        LOOKUP_KEY_HOLDER.set(dataSourceName);
    }


    public static void remove() {
        LOOKUP_KEY_HOLDER.remove();
    }

    public static <T> T use(String dataSourceName, Supplier<T> supplier) {
        String previous = get();
        try {
            set(dataSourceName);
            return supplier.get();
        } finally {
            if (previous == null) {
                remove();
            } else {
                set(previous);
            }
        }
    }
}
