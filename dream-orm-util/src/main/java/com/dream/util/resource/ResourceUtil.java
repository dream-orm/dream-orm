package com.dream.util.resource;

import com.dream.util.exception.DreamRunTimeException;

import java.io.InputStream;
import java.util.List;

/**
 * 资源加载静态门面。
 * 委托给可替换的 {@link ResourceLoader}，并把扫描过程中的受检异常统一转换为运行时异常。
 */
public class ResourceUtil {

    private static ResourceLoader resourceLoader = new DefaultResourceLoader();

    public static InputStream getResourceAsStream(String resource) {
        return resourceLoader.getResourceAsStream(resource);
    }


    public static List<Class> getResourceAsClass(String name) {
        try {
            return resourceLoader.getResourceAsClass(name);
        } catch (Exception e) {
            throw DreamRunTimeException.of("扫描并加载类" + name + "匹配的资源失败", e);
        }
    }
}
