package com.dream.util.reflection.factory;

import com.dream.util.exception.DreamRunTimeException;
import com.dream.util.reflection.wrapper.CollectionObjectFactoryWrapper;

import java.util.Collection;
import java.util.List;

/**
 * 集合类型对象工厂。
 * 属性写入按集合语义追加元素；读取数字属性时按 List 索引取元素，非数字属性返回集合本身。
 */
public class CollectionObjectFactory implements ObjectFactory {

    protected CollectionObjectFactoryWrapper factoryWrapper;
    Collection result;

    public CollectionObjectFactory(Collection target) {
        this(target, null);
    }

    public CollectionObjectFactory(Collection target, CollectionObjectFactoryWrapper factoryWrapper) {
        this.result = target;
        this.factoryWrapper = factoryWrapper;
    }

    @Override
    public void set(String property, Object value) {
        result.add(value);
    }

    @Override
    public Object get(String property) {
        return get(result, property);
    }

    @Override
    public Object getObject() {
        return result;
    }

    @Override
    public boolean contains(String property) {
        if (property == null || !(result instanceof List)) {
            return false;
        }
        if (property.isEmpty()
                || !Character.isDigit(property.charAt(0))) {
            return false;
        }
        int index = Integer.parseInt(property);
        return index >= 0 && index < result.size();
    }

    protected Object get(Collection result, String property) {
        if (property != null && Character.isDigit(property.charAt(0))) {
            if (!(result instanceof List)) {
                throw new DreamRunTimeException(result.getClass().getName() + "不支持根据索引获取值");
            }
            List<?> resultList = (List) result;
            int index = Integer.parseInt(property);
            if (index < resultList.size()) {
                return resultList.get(index);
            } else {
                return null;
            }
        } else {
            return result;
        }
    }
}
