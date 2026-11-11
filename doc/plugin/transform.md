---
description: "TransformInject 的关键字清单加载方式、TransformHandler 签名与自定义判断逻辑。"
---

# 关键字转义

当 `desc`、`order` 这类数据库关键字被用作列名时，SQL 解析器可能误判，用关键字插件按清单转义。

## 启用

```java
@Bean
public Inject[] injects() {
    return new Inject[]{new TransformInject(
            new InterceptTransformHandler("keyword.txt")
    )};
}
```

`InterceptTransformHandler`（`com.dream.mate.transform.inject`）有两个构造器：

| 构造器 | 说明 |
| --- | --- |
| `InterceptTransformHandler(String resource)` | 从类路径资源读关键字，**一行一个** |
| `InterceptTransformHandler(Set<String> filterSet)` | 直接传入关键字集合 |

内置判断逻辑：列名命中清单，且当前 `invokerList` 中不含 `MarkInvoker` / `RepInvoker` / `ForEachInvoker` 时才返回 `true`（即确实是标识符而不是参数位置）。

## 自定义判断

```java
public interface TransformHandler {
    boolean intercept(String column, List<Invoker> invokerList);
}
```

```java
new TransformInject(new TransformHandler() {
    @Override
    public boolean intercept(String column, List<Invoker> invokerList) {
        return RESERVED.contains(column.toLowerCase());
    }
});
```

`keyword.txt` 放在 `src/main/resources` 下即可；建议把目标数据库的保留字列表按方言分别维护。

## 相关

- [插件启用方式](/plugin/)
- [支持的数据库](/guide/database)
- [常见问题](/question/)
