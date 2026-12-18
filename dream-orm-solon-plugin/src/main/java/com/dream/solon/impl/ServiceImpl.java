package com.dream.solon.impl;

import com.dream.template.mapper.TemplateMapper;
import org.noear.solon.annotation.Bean;

/**
 * Solon 环境下的通用 Service 基类。
 * 在模板层通用增删改查能力之外，通过 Solon 容器注入主 {@link TemplateMapper}。
 */
public abstract class ServiceImpl<ListView, EditView> extends com.dream.template.service.ServiceImpl<ListView, EditView> {
    public ServiceImpl() {
        super(null);
    }

    @Bean
    public void setTemplateMapper(TemplateMapper templateMapper) {
        this.templateMapper = templateMapper;
    }
}
