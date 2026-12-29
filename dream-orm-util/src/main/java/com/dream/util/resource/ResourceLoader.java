package com.dream.util.resource;

import java.io.InputStream;
import java.util.List;

/**
 * 类路径资源与类扫描抽象。
 * 隔离不同运行环境的资源发现方式，便于框架集成模块替换默认实现。
 */
public interface ResourceLoader {
    InputStream getResourceAsStream(String name);

    List<Class> getResourceAsClass(String name) throws Exception;

    ClassLoader getClassLoader();
}
