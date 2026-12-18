package com.dream.system.inject.factory;

import com.dream.system.config.MethodInfo;
import com.dream.system.inject.*;
import com.dream.util.common.ObjectUtil;

import java.util.*;

/**
 * 默认注入器工厂。
 * 注册内置 Action、Annotation、Page、Scan 注入器，并按 {@link Inject#order()} 稳定排序执行。
 */
public class DefaultInjectFactory implements InjectFactory {
    private Map<Class<? extends Inject>, Inject> injectMap = new LinkedHashMap<>();

    public DefaultInjectFactory() {
        injectMap.put(ActionInject.class, new ActionInject());
        injectMap.put(AnnotationInject.class, new AnnotationInject());
        injectMap.put(PageInject.class, new PageInject(true));
        injectMap.put(ScanInject.class, new ScanInject());
    }

    @Override
    public void addInjects(Inject... injects) {
        if (!ObjectUtil.isNull(injects)) {
            for (Inject inject : injects) {
                injectMap.put(inject.getClass(), inject);
            }
            Inject pageInject = injectMap.remove(PageInject.class);
            Inject scanInject = injectMap.remove(ScanInject.class);
            injectMap.put(PageInject.class, pageInject);
            injectMap.put(ScanInject.class, scanInject);
        }
    }

    @Override
    public void inject(MethodInfo methodInfo) {
        List<Inject> injectList = new ArrayList<>(injectMap.values());
        injectList.sort(
                Comparator.comparingInt(Inject::order)
        );
        for (Inject inject : injectList) {
            inject.inject(methodInfo);
        }
    }
}
