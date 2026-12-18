package com.dream.mate.share.strategy;

import com.dream.mate.share.annotation.Share;
import com.dream.mate.share.holder.DataSourceHolder;
import com.dream.system.config.MappedStatement;

import java.lang.reflect.Method;

/**
 * 默认分片策略。
 * 仅在线程尚未指定数据源时，从 Mapper 方法或其声明类上的 {@link Share} 注解读取路由名称。
 */
public class DefaultShardStrategy implements ShardStrategy {
    @Override
    public String strategy(MappedStatement mappedStatement) {
        String dataSourceName = DataSourceHolder.get();
        if (dataSourceName == null) {
            Share share;
            Method method = mappedStatement.getMethod();
            if (method != null) {
                share = method.getAnnotation(Share.class);
                if (share == null) {
                    share = method.getDeclaringClass().getAnnotation(Share.class);
                }
                if (share != null) {
                    return share.value();
                }
            }
        }
        return null;
    }
}
