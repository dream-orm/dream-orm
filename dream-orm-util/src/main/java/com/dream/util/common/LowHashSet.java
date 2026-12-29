package com.dream.util.common;

import java.util.Collection;
import java.util.HashSet;
import java.util.Locale;

/**
 * 元素大小写不敏感的字符串集合。
 * 写入时统一按 {@link Locale#ENGLISH} 转为小写，用于 SQL 关键字、方言名称等标识匹配。
 */
public class LowHashSet extends HashSet<String> {
    public LowHashSet() {
    }

    public LowHashSet(Collection<String> collection) {
        if (!ObjectUtil.isNull(collection)) {
            addAll(collection);
        }
    }

    @Override
    public boolean add(String s) {
        return super.add(s.toLowerCase(Locale.ENGLISH));
    }

    @Override
    public boolean addAll(Collection<? extends String> c) {
        boolean modified = false;
        for (String s : c) {
            modified |= add(s);
        }
        return modified;
    }

    @Override
    public boolean contains(Object o) {
        if (o instanceof String) {
            return super.contains(((String) o).toLowerCase(Locale.ENGLISH));
        } else {
            return false;
        }
    }
}
