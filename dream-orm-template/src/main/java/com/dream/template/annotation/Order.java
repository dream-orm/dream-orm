package com.dream.template.annotation;

/**
 * 模板固定排序方向。
 * 保存渲染到 SQL 的升降序关键字，并供 {@link Sort} 注解声明字段排序规则。
 */
public enum Order {
    ASC("asc"),
    DESC("desc");
    private String orderType;

    Order(String orderType) {
        this.orderType = orderType;
    }

    public String getOrderType() {
        return orderType;
    }
}
