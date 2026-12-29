package com.dream.system.mapper;

import com.dream.system.config.Configuration;
import com.dream.system.config.MethodInfo;
import com.dream.system.core.session.Session;

import java.util.Collection;


/**
 * Mapper 代理工厂接口。
 * 将业务接口注册到配置中，并为 Session 创建绑定该会话的 Mapper 代理。
 */
public interface MapperFactory {

    void add(MethodInfo methodInfo);

    MethodInfo get(String id);

    boolean addMapper(Configuration configuration, Class<?> type);

    <T> T getMapper(Class<T> type, Session session);

    Collection<Class> getMapperTypeList();
}
