package com.dream.boot.impl;

import com.dream.template.mapper.TemplateMapper;
import org.springframework.beans.factory.annotation.Autowired;

/**
 * Spring 环境下的通用 Service 基类。
 * 在模板层通用增删改查能力之外，通过容器自动注入主 {@link TemplateMapper}。
 */
public abstract class ServiceImpl<ListView, EditView> extends com.dream.template.service.ServiceImpl<ListView, EditView> {
    public ServiceImpl() {
        super(null);
    }

    @Autowired
    public void setTemplateMapper(TemplateMapper templateMapper) {
        this.templateMapper = templateMapper;
    }
}
