---
description: "12 个校验注解、@Validated 自定义机制、@Wrap 数据填充与 Wrapper 接口。"
---

# 数据填充与校验

模板操作与 `IService` 在插入 / 更新 / 删除时会自动执行字段校验与值填充，规则由字段注解描述。

## 校验注解

全部位于 `com.dream.template.annotation.validate`，均为 `@Target(FIELD)` + `@Validated(XxxValidator.class)`，`msg()` 都是 **String 且必填**：

| 注解 | 属性 | 说明 |
| --- | --- | --- |
| `@NotNull` | `msg` | 不能为 null |
| `@Null` | `msg` | 必须为 null |
| `@NotBlank` | `msg` | 字符串非空白 |
| `@Length` | `msg`、`min=-1`、`max=-1` | 字符串长度 |
| `@Size` | `msg`、`min=-1`、`max=-1` | 集合/数组大小 |
| `@Min` | `msg`、`value`（double，必填） | 最小值 |
| `@Max` | `msg`、`value`（double，必填） | 最大值 |
| `@Range` | `msg`、`min=-1`、`max=-1` | 数值区间 |
| `@Pattern` | `msg`、`regex`（必填） | 正则匹配 |
| `@AssertTrue` | `msg` | 必须为 true |
| `@AssertFalse` | `msg` | 必须为 false |
| `@NotExist` | `msg`、`table=""`、`column=""` | 与数据库联动的唯一性校验 |

```java
@View(Account.class)
public class ValidatedAccountView {
    @NotNull(msg = "主键不能为空")
    private Integer id;

    @NotBlank(msg = "名称不能为空")
    @Length(msg = "名称长度必须在 1-6 之间", min = 1, max = 6)
    private String name;

    @NotExist(msg = "名称已存在")
    private String email;
}
```

`@NotExist` 的 `table` 为空时取当前类型对应表名，`column` 为空时取字段名；它只在 `Command.INSERT` 前生效，会通过 `select 1 from <table> where <column>=@arg(v) limit 1` 检查待写入值是否已存在。

`UPDATE` 和 `DELETE` 不会触发 `@NotExist`：删除已有记录时不应执行“值必须不存在”校验，更新场景要排除当前主键，需要额外的主键上下文，当前版本不会伪装成已支持。此类场景应使用显式查询或自定义 `Validator`。

::: warning
校验失败时抛 `ValidatedRunTimeException`，消息就是 `msg()`。所有校验注解都要求写 `msg`，不写编译不过。
:::

## 自定义校验注解

`@Validated` 只能标在**注解类型**上，值为 `Validator` 实现：

```java
@Validated(MyValidator.class)
@Retention(RetentionPolicy.RUNTIME)
@Target(ElementType.FIELD)
public @interface MyRule {
    String msg();
    int limit();
}
```

```java
public interface Validator<T> {
    default boolean isValid(Session session, Class type, Field field, Command command) {
        return true;
    }
    // 返回非空字符串即表示校验失败（该字符串为错误消息）
    String validate(T value, Map<String, Object> paramMap);
}
```

`ValidateMapper` 会把注解属性（含 `msg`、`limit` 等）转成 `paramMap` 传给 `validate()`；`isValid()` 可决定是否启用，`Command.BATCH` 会逐个元素校验。

## 数据填充：@Wrap

`com.dream.template.annotation.Wrap` 的属性：

| 属性 | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `wrapper` | `Class<? extends Wrapper>` | `DefaultWrapper.class` | 填充器 |
| `wrapType` | `WrapType` | `INSERT_UPDATE` | 生效时机 |
| `value` | `String` | `""` | 传给填充器的自定义参数 |

`WrapType` 枚举：`NONE(0)` / `INSERT(1)` / `UPDATE(2)` / `INSERT_UPDATE(3)`。

```java
@View(Account.class)
public class AccountEditView {
    @Wrap("0")                                  // 值为 null 时填 "0"
    private Integer delFlag;

    @Wrap(wrapper = CurrentUserWrapper.class, wrapType = WrapType.INSERT)
    private Long createBy;

    @Wrap(wrapper = CurrentTimeWrapper.class, wrapType = WrapType.INSERT_UPDATE)
    private Date updateTime;
}
```

::: warning 内置实现
内置填充器只有 `DefaultWrapper`，`@Wrap` 的属性名是 `wrapper`、`wrapType` 与 `value`。
:::

## Wrapper 接口

```java
public interface Wrapper {
    default void init(Class<?> fieldType, String arg) { }
    Object wrap(Object value);
}
```

`DefaultWrapper.init()` 把 `@Wrap.value()` 字符串按字段类型转换（String / int / float / double / long / Enum / boolean / char / byte / short 等，不支持则抛异常）；`wrap()` 在原值为 `null` 时返回该默认值，否则原样返回。

自定义填充器：

```java
public class CurrentUserWrapper implements Wrapper {
    private Object current;

    @Override
    public void init(Class<?> fieldType, String arg) {
        this.current = LoginHelper.getUserId();
    }

    @Override
    public Object wrap(Object value) {
        return value == null ? current : value;
    }
}
```

`WrapMapper` 按 `wrapType.getCode()` 与当前命令做位与判断决定是否生效，执行前调用 `wrapper.wrap(value)`。

## 相关

- [模板操作](/usage/template)
- [条件与排序](/reference/conditions)
- [IService 业务层](/usage/service)
