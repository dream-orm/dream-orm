package com.dream.system.cache;

import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.StringJoiner;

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
    private List<Integer> updateList = new ArrayList<>(8);

    public CacheKey() {
        this.hashcode = DEFAULT_HASHCODE;
        this.multiplier = DEFAULT_MULTIPLIER;
        this.count = 0;
    }

    public void update(Object... objects) {
        if (objects != null && objects.length > 0) {
            for (int i = 0; i < objects.length; i++) {
                int baseHashCode = Objects.hashCode(objects[i]);
                count++;
                checksum += baseHashCode;
                baseHashCode *= count;
                hashcode = multiplier * hashcode + baseHashCode;
                updateList.add(baseHashCode);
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
            int thisCode = updateList.get(i);
            int thatCode = cacheKey.updateList.get(i);
            if (thisCode != thatCode) {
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
        updateList.stream().map(Objects::toString).forEach(returnValue::add);
        return returnValue.toString();
    }

    @Override
    public int hashCode() {
        return hashcode;
    }


    @Override
    public final CacheKey clone() {
        CacheKey clonedCacheKey;
        ArrayList<Integer> cloneUpdateList = new ArrayList<>(updateList);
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
