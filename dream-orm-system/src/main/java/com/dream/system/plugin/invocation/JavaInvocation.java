package com.dream.system.plugin.invocation;

import java.lang.reflect.Method;

/**
 * Java 反射方法调用上下文。
 * 向插件提供目标对象、被调用方法和参数，并通过 {@link #proceed()} 转发到原方法。
 */
public class JavaInvocation implements Invocation {
    private final Object target;
    private final Method method;
    private final Object[] args;

    public JavaInvocation(Object target, Method method, Object[] args) {
        this.target = target;
        this.method = method;
        this.args = args;
    }

    @Override
    public Object proceed() throws Throwable {
        return method.invoke(target, args);
    }

    @Override
    public Object getTarget() {
        return target;
    }

    @Override
    public Method getMethod() {
        return method;
    }

    @Override
    public Object[] getArgs() {
        return args;
    }
}
