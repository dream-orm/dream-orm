---
description: "@Processor + ActionProcessor 字段拦截机制、@Fetch 的真实属性与自定义脱敏注解示例。"
---

# 字段拦截

字段拦截让你在**结果集逐行映射**时改写某个字段的值，可实现脱敏、解密、字典翻译、一对一/一对多装配。内置的 `@Fetch` 就是基于这套机制实现的。

## 三个扩展点

| 类型 | 全名 | 关键方法 |
| --- | --- | --- |
| 元注解 | `com.dream.system.annotation.Processor` | `Class<? extends ActionProcessor> value()`，只能标在**注解类型**上 |
| 处理器接口 | `com.dream.system.action.ActionProcessor`（`extends LoopAction`） | `void init(Field field, Map<String, Object> paramMap, Configuration configuration)` |
| 循环动作 | `com.dream.system.core.action.LoopAction` | `void loop(Object row, MappedStatement mappedStatement, Session session)` |

`ActionInject` 会扫描结果类型字段上的 `@Processor` 注解，把对应 `ActionProcessor` 注册成 `LoopAction`，在结果遍历时逐行调用。

## 内置的 @Fetch

```java
@Processor(FetchActionProcessor.class)
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Fetch {
    String value();                    // 子查询 SQL
    boolean reuse() default true;      // 复用首次编译的 MethodInfo
}
```

```java
@View(Account.class)
public class AccountWithDeptView {
    private Integer id;
    private Integer deptId;

    @Fetch("select name from dept where id=@?(deptId)")
    private String deptName;
}
```

`FetchActionProcessor` 在 `init()` 中读取 `value` 与 `reuse`；`reuse = true` 时复用已编译的 `MappedStatement` 以提升性能，`false` 时每次重新执行 `session.execute(methodInfo, objectRow)`。

::: danger 动态条件必须关掉复用
子查询里含 `@not` / `@non` / `@between` / `@foreach` 等需要按参数动态计算的条件时，必须写 `@Fetch(value = "...", reuse = false)`，否则第二次调用会沿用上一次的解析结果。源码中**没有** `fast` 属性（升级日志里 v1.4.0 的「fetch 增加 fast 参数」是早期命名，当前为 `reuse`）。
:::

## 自定义脱敏注解

```java
@Processor(MaskProcessor.class)
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface Mask {
    String value() default "*";
}
```

```java
public class MaskProcessor implements ActionProcessor {
    private Field field;
    private String mask;

    @Override
    public void init(Field field, Map<String, Object> paramMap, Configuration configuration) {
        this.field = field;
        this.mask = String.valueOf(paramMap.get("value"));
    }

    @Override
    public void loop(Object row, MappedStatement mappedStatement, Session session) {
        // 从 row 读取原值，脱敏后写回（可用 ObjectWrapper 简化）
    }
}
```

`init()` 能拿到字段、注解参数（由 `ReflectUtil.getAnnotationMap` 转换）与全局 `Configuration`；`loop()` 里的 `Session` 可用于发起子查询（`@Fetch` 正是这么做的）。

::: info
源码中只有 `@Fetch` 一处使用了 `@Processor`；`EasyFetch` 已在 v1.4.0 删除。
:::

## 相关

- [表类与视图类](/core/table-view)
- [字段映射规则](/core/mapping)
- [插件启用方式](/plugin/)
