package com.dream.generator;

import com.dream.system.util.SystemUtil;

/**
 * 代码生成处理器抽象基类。
 * 根据基础包、可选模块名和表名推导 Controller、Service、实体及视图类的全限定名；
 * 模板资源和覆盖策略等由 {@link GeneratorHandler} 的默认方法提供。
 */
public abstract class AbstractGeneratorHandler implements GeneratorHandler {

    protected abstract String basePackage();

    protected String moduleName(String table) {
        return null;
    }

    protected String className(String table) {
        String name = SystemUtil.underlineToCamel(table);
        return Character.toUpperCase(name.charAt(0)) + name.substring(1);
    }

    private String packageName(String table) {
        String basePackage = basePackage();
        String moduleName = moduleName(table);
        if (moduleName == null || moduleName.isEmpty()) {
            return basePackage;
        } else {
            return basePackage + "." + moduleName;
        }
    }

    @Override
    public String controllerClassName(String table) {
        return packageName(table) + ".controller." + className(table) + "Controller";
    }

    @Override
    public String serviceClassName(String table) {
        return packageName(table) + ".service.I" + className(table) + "Service";
    }

    @Override
    public String serviceImplClassName(String table) {
        return packageName(table) + ".service." + className(table) + "ServiceImpl";
    }

    @Override
    public String tableClassName(String table) {
        return packageName(table) + ".table." + className(table);
    }

    @Override
    public String voClassName(String table) {
        return packageName(table) + ".view." + className(table) + "Vo";
    }

    @Override
    public String boClassName(String table) {
        return packageName(table) + ".view." + className(table) + "Bo";
    }

    @Override
    public String dtoClassName(String table) {
        return packageName(table) + ".view." + className(table) + "Dto";
    }
}
