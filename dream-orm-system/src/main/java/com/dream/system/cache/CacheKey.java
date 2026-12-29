package com.dream.system.cache;

import java.util.*;

/**
 * 缓存键。
 * 按加入顺序保存每个对象的增量摘要，支持 equals/hashCode、字符串化和浅层列表复制的 clone。
 */
public class CacheKey implements Cloneable {


    private static final int DEFAULT_MULTIPLIER = 37;
    private static final int DEFAULT_HASHCODE = 17;

    private final int multiplier;
    private int hashcode;
    private long checksum;
    private int count;
    private List<Object> updateList = new ArrayList<>(8);

    public CacheKey() {
        this.hashcode = DEFAULT_HASHCODE;
        this.multiplier = DEFAULT_MULTIPLIER;
        this.count = 0;
    }

    private static int deepHashCode(Object value) {
        if (value != null && value.getClass().isArray()) {
            return Arrays.deepHashCode(new Object[]{value});
        }
        return Objects.hashCode(value);
    }

    private static String valueToString(Object value) {
        if (value != null && value.getClass().isArray()) {
            return Arrays.deepToString(new Object[]{value});
        }
        return Objects.toString(value);
    }

    public void update(Object... objects) {
        if (objects != null && objects.length > 0) {
            for (int i = 0; i < objects.length; i++) {
                Object value = objects[i];
                int baseHashCode = deepHashCode(value);
                count++;
                checksum += baseHashCode;
                baseHashCode *= count;
                hashcode = multiplier * hashcode + baseHashCode;
                // 同时保存原始值，避免仅凭哈希碰撞误命中其他缓存。
                updateList.add(value);
            }
        }
    }

    @Override
    public boolean equals(Object object) {
        if (this == object) {
            return true;
        }
        if (!(object instanceof CacheKey)) {
            return false;
        }

        final CacheKey cacheKey = (CacheKey) object;

        if (hashcode != cacheKey.hashcode || checksum != cacheKey.checksum || count != cacheKey.count) {
            return false;
        }
        for (int i = 0; i < updateList.size(); i++) {
            if (!Objects.deepEquals(
                    updateList.get(i),
                    cacheKey.updateList.get(i)
            )) {
                return false;
            }
        }
        return true;
    }

    @Override
    public String toString() {
        StringJoiner returnValue = new StringJoiner(":");
        returnValue.add(String.valueOf(hashcode));
        returnValue.add(String.valueOf(checksum));
        updateList.stream()
                .map(CacheKey::valueToString)
                .forEach(returnValue::add);
        return returnValue.toString();
    }

    /**
     * 生成无歧义的字符串键，供 Map 键等无法直接使用 CacheKey 的场景。
     * 每个原始值都携带长度，避免冒号拼接造成边界歧义。
     */
    public String toKeyString() {
        StringBuilder builder = new StringBuilder();
        builder.append(hashcode)
                .append(':')
                .append(checksum)
                .append(':')
                .append(count);
        for (Object value : updateList) {
            String text = valueToString(value);
            builder.append(':')
                    .append(text.length())
                    .append(':')
                    .append(text);
        }
        return builder.toString();
    }

    @Override
    public int hashCode() {
        return hashcode;
    }

    @Override
    public final CacheKey clone() {
        CacheKey clonedCacheKey;
        ArrayList<Object> cloneUpdateList = new ArrayList<>(updateList);
        try {
            clonedCacheKey = (CacheKey) super.clone();
            clonedCacheKey.updateList = cloneUpdateList;
            return clonedCacheKey;
        } catch (CloneNotSupportedException e) {
            clonedCacheKey = new CacheKey();
            clonedCacheKey.updateList = cloneUpdateList;
            clonedCacheKey.count = count;
            clonedCacheKey.hashcode = hashcode;
            clonedCacheKey.checksum = checksum;
            return clonedCacheKey;
        }
    }
}
