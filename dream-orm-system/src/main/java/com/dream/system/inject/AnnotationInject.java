package com.dream.system.inject;

import com.dream.system.config.MethodInfo;
import com.dream.util.common.ObjectUtil;

import java.lang.annotation.Annotation;
import java.lang.reflect.Method;

/**
 * Mapper 方法注解注入器。
 * 将方法上声明的自定义注解写入 MethodInfo，供后续编译和插件读取。
 */
public class AnnotationInject implements Inject {

    @Override
    public int order() {
        return 10;
    }

    @Override
    public void inject(MethodInfo methodInfo) {
        Method method = methodInfo.getMethod();
        if (method != null) {
            Annotation[] annotations = method.getDeclaredAnnotations();
            if (!ObjectUtil.isNull(annotations)) {
                for (Annotation annotation : annotations) {
                    Class<Annotation> annotationType = (Class<Annotation>) annotation.annotationType();
                    methodInfo.set(annotationType, annotation);
                }
            }
        }
    }
}
