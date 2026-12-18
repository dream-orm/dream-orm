package com.dream.system.plugin.factory;

import com.dream.system.plugin.interceptor.Interceptor;
import com.dream.system.plugin.invocation.JavaInvocation;
import com.dream.util.common.ObjectUtil;
import com.dream.util.exception.DreamRunTimeException;
import com.dream.util.reflect.ReflectUtil;

import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.lang.reflect.Proxy;
import java.util.*;
import java.util.concurrent.ConcurrentHashMap;
import java.util.stream.Collectors;

/**
 * 基于 JDK 动态代理的插件工厂。
 * 为每个原目标类型与拦截器组合缓存需要代理的接口和命中方法；只拦截声明了拦截方法的接口，其余方法原样转发。
 */
public class ProxyPluginFactory extends AbstractPluginFactory {
    Map<ProxyKey, Interface> interfaceMap = new ConcurrentHashMap<>(4);

    @Override
    public Object plugin(Object origin, Object target, Interceptor interceptor) {
        ProxyKey key = new ProxyKey(
                origin.getClass(),
                interceptor.getClass()
        );
        Interface anInterface = interfaceMap.get(key);
        if (anInterface == null) {
            synchronized (this) {
                anInterface = interfaceMap.get(key);
                if (anInterface == null) {
                    Class[] interfaces;
                    List<Class> interfaceList = getAllInterface(origin);
                    Set<Method> methods;
                    try {
                        methods = interceptor.methods();
                    } catch (Exception e) {
                        throw new DreamRunTimeException("获取拦截方法失败", e);
                    }
                    if (!ObjectUtil.isNull(interfaceList) && !ObjectUtil.isNull(methods)) {
                        List<Class> filterInterfaceList = new ArrayList<>();
                        Set<? extends Class<?>> classSet = methods.stream().map(method -> method.getDeclaringClass()).collect(Collectors.toSet());
                        for (Class interfaceType : interfaceList) {
                            if (classSet.contains(interfaceType)) {
                                filterInterfaceList.add(interfaceType);
                                break;
                            }
                        }
                        interfaces = filterInterfaceList.toArray(new Class[0]);
                    } else {
                        interfaces = new Class[0];
                    }
                    anInterface = new Interface(interfaces, methods);
                    interfaceMap.put(key, anInterface);
                }
            }
        }
        Set<Method> methods = anInterface.methods;
        if (anInterface.interfaces.length > 0) {
            return Proxy.newProxyInstance(target.getClass().getClassLoader(), anInterface.interfaces, (proxy, method, args) -> {
                try {
                    if (methods.contains(method)) {
                        return interceptor.interceptor(new JavaInvocation(target, method, args));
                    } else {
                        return method.invoke(target, args);
                    }
                } catch (InvocationTargetException e) {
                    throw e.getTargetException();
                }
            });
        } else {
            return target;
        }
    }

    protected int hash(Object origin, Interceptor interceptor) {
        return new ProxyKey(
                origin.getClass(),
                interceptor.getClass()
        ).hashCode();
    }

    protected List<Class> getAllInterface(Object origin) {
        return ReflectUtil.find(origin.getClass(), type -> {
            if (type.isInterface()) {
                return Arrays.asList(type);
            } else {
                return null;
            }
        });
    }

    /**
     * 以原始目标类型和拦截器类型作为精确缓存键，避免组合哈希碰撞。
     */
    private static final class ProxyKey {
        private final Class<?> originType;
        private final Class<?> interceptorType;

        private ProxyKey(
                Class<?> originType,
                Class<?> interceptorType
        ) {
            this.originType = originType;
            this.interceptorType = interceptorType;
        }

        @Override
        public boolean equals(Object object) {
            if (this == object) {
                return true;
            }
            if (!(object instanceof ProxyKey)) {
                return false;
            }
            ProxyKey proxyKey = (ProxyKey) object;
            return originType == proxyKey.originType
                    && interceptorType == proxyKey.interceptorType;
        }

        @Override
        public int hashCode() {
            return 31 * System.identityHashCode(originType)
                    + System.identityHashCode(interceptorType);
        }
    }

    /**
     * 缓存代理所需的接口集合以及交由此拦截器处理的方法集合。
     */
    class Interface {
        private Class[] interfaces;
        private Set<Method> methods;

        public Interface(Class[] interfaces, Set<Method> methods) {
            this.interfaces = interfaces;
            this.methods = methods;
        }
    }
}
