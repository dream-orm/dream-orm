package com.dream.template.util;

/**
 * 实体字段声明的固定排序项。
 * 保存待排序列名或属性名，以及 ASC/DESC 对应的排序类型。
 */
public class SortObject {
    private String property;
    private String orderType;

    public SortObject(String property, String orderType) {
        this.property = property;
        this.orderType = orderType;
    }

    public String getProperty() {
        return property;
    }

    public String getOrderType() {
        return orderType;
    }
}
