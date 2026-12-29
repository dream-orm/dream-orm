package com.dream.util.reflection.wrapper;


import com.dream.util.reflect.ReflectUtil;
import com.dream.util.reflection.factory.CollectionObjectFactory;
import com.dream.util.reflection.factory.ObjectFactory;

import java.util.Collection;

/**
 * 通用集合类型对象工厂选择器。
 * 目标为空时按声明的集合类型实例化，否则复用到传入集合，并创建 {@link CollectionObjectFactory}。
 */
public class CollectionObjectFactoryWrapper implements ObjectFactoryWrapper {
    protected Class<? extends Collection> type;

    public CollectionObjectFactoryWrapper(Class<? extends Collection> type) {
        this.type = type;
    }

    @Override
    public ObjectFactory newObjectFactory(Object target) {
        if (target == null) {
            return new CollectionObjectFactory(ReflectUtil.create(type), this);
        } else {
            return new CollectionObjectFactory((Collection) target, this);
        }
    }
}
