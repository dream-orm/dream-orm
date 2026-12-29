package com.dream.util.common;


import java.util.HashMap;
import java.util.Locale;
import java.util.Map;
import java.util.function.BiFunction;
import java.util.function.Function;

/**
 * 键大小写不敏感的字符串 Map。
 * 存取和包含判断都会按 {@link Locale#ENGLISH} 转为小写，非字符串键不参与匹配。
 */
public class LowHashMap<T> extends HashMap<String, T> {
    public LowHashMap() {

    }

    public LowHashMap(int initialCapacity) {
        super(initialCapacity);
    }

    private static String normalize(String key) {
        return key == null ? null : key.toLowerCase(Locale.ENGLISH);
    }

    @Override
    public T put(String key, T value) {
        return super.put(normalize(key), value);
    }

    @Override
    public T get(Object key) {
        if (key == null) {
            return super.get(null);
        }
        if (!(key instanceof String)) {
            return null;
        }
        return super.get(normalize((String) key));
    }

    @Override
    public boolean containsKey(Object key) {
        if (key == null) {
            return super.containsKey(null);
        }
        if (!(key instanceof String)) {
            return false;
        }
        return super.containsKey(normalize((String) key));
    }

    @Override
    public T getOrDefault(Object key, T defaultValue) {
        if (key == null) {
            return super.getOrDefault(null, defaultValue);
        }
        if (!(key instanceof String)) {
            return defaultValue;
        }
        return super.getOrDefault(
                normalize((String) key),
                defaultValue
        );
    }

    @Override
    public T putIfAbsent(String key, T value) {
        return super.putIfAbsent(normalize(key), value);
    }

    @Override
    public void putAll(Map<? extends String, ? extends T> map) {
        for (Entry<? extends String, ? extends T> entry : map.entrySet()) {
            put(entry.getKey(), entry.getValue());
        }
    }

    @Override
    public T remove(Object key) {
        if (key == null) {
            return super.remove(null);
        }
        if (!(key instanceof String)) {
            return null;
        }
        return super.remove(normalize((String) key));
    }

    @Override
    public boolean remove(Object key, Object value) {
        if (key == null) {
            return super.remove(null, value);
        }
        if (!(key instanceof String)) {
            return false;
        }
        return super.remove(normalize((String) key), value);
    }

    @Override
    public boolean replace(String key, T oldValue, T newValue) {
        return super.replace(normalize(key), oldValue, newValue);
    }

    @Override
    public T replace(String key, T value) {
        return super.replace(normalize(key), value);
    }

    @Override
    public T computeIfAbsent(
            String key,
            Function<? super String, ? extends T> mappingFunction
    ) {
        return super.computeIfAbsent(normalize(key), mappingFunction);
    }

    @Override
    public T computeIfPresent(
            String key,
            BiFunction<? super String, ? super T, ? extends T>
                    remappingFunction
    ) {
        return super.computeIfPresent(
                normalize(key),
                remappingFunction
        );
    }

    @Override
    public T compute(
            String key,
            BiFunction<? super String, ? super T, ? extends T>
                    remappingFunction
    ) {
        return super.compute(normalize(key), remappingFunction);
    }

    @Override
    public T merge(
            String key,
            T value,
            BiFunction<? super T, ? super T, ? extends T>
                    remappingFunction
    ) {
        return super.merge(
                normalize(key),
                value,
                remappingFunction
        );
    }

    @Override
    @SuppressWarnings("unchecked")
    public LowHashMap<T> clone() {
        return (LowHashMap<T>) super.clone();
    }
}
