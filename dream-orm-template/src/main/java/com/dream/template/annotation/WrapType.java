package com.dream.template.annotation;

/**
 * 字段值自动包装操作类型。
 * 用枚举编号区分插入、更新以及插入更新共用的默认值包装范围。
 */
public enum WrapType {
    NONE(0), INSERT(1), UPDATE(2), INSERT_UPDATE(3);
    private final int code;

    WrapType(int code) {
        this.code = code;
    }

    public int getCode() {
        return code;
    }
}
