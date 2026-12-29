package com.dream.drive.config;

import java.util.List;
import java.util.Map;

/**
 * dream-orm 外部属性模型。
 * 保存方言类名、注入器类名、分页与调试等可由配置文件设置的选项。
 */
public class DreamProperties {

    private String toSQL;

    private String cache;

    private String myFunctionFactory;

    private String[] Interceptors;

    private String[] injects;

    private String[] listeners;

    private List<String> mapperPackages;

    private List<String> tablePackages;

    private Map<String, Map<String, Object>> datasource;

    public String getToSQL() {
        return toSQL;
    }

    public void setToSQL(String toSQL) {
        this.toSQL = toSQL;
    }

    public String getCache() {
        return cache;
    }

    public void setCache(String cache) {
        this.cache = cache;
    }

    public String getMyFunctionFactory() {
        return myFunctionFactory;
    }

    public void setMyFunctionFactory(String myFunctionFactory) {
        this.myFunctionFactory = myFunctionFactory;
    }

    public String[] getInterceptors() {
        return Interceptors;
    }

    public void setInterceptors(String[] interceptors) {
        Interceptors = interceptors;
    }

    public String[] getInjects() {
        return injects;
    }

    public void setInjects(String[] injects) {
        this.injects = injects;
    }

    public String[] getListeners() {
        return listeners;
    }

    public void setListeners(String[] listeners) {
        this.listeners = listeners;
    }

    public Map<String, Map<String, Object>> getDatasource() {
        return datasource;
    }

    public void setDatasource(Map<String, Map<String, Object>> datasource) {
        this.datasource = datasource;
    }
}
