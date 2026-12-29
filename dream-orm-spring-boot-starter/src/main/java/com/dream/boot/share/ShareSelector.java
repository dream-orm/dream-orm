package com.dream.boot.share;

import org.springframework.context.annotation.ImportSelector;
import org.springframework.core.type.AnnotationMetadata;

/**
 * {@code @EnableShare} 的条件导入选择器。
 * 导入 {@link DataSourceConfiguration}，按注解标记启用数据源分片配置。
 */
public class ShareSelector implements ImportSelector {
    @Override
    public String[] selectImports(AnnotationMetadata importingClassMetadata) {
        return new String[]{DataSourceConfiguration.class.getName()};
    }
}
