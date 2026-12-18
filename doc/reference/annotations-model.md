---
description: "@Table、@View、@Id、@Column、@Value、@Fetch 的精确属性与默认值。"
---

# 表与视图注解

模型注解主要位于 `com.dream.system.annotation`，全部是 `@Retention(RUNTIME)`。

| 注解 | Target | 属性（类型 / 默认值） | 说明 |
| --- | --- | --- | --- |
| `@Table` | `TYPE` | `String value() default ""` | 表名；为空时按类名驼峰转下划线 |
| `@View` | `TYPE` | `Class<?> value()` **必填** | 引用的表类 |
| `@Id` | `FIELD` | 无 | 主键，可标注多个形成复合主键 |
| `@Column` | `FIELD` | `String value() default ""`、`int jdbcType() default Types.NULL` | 列名与 JDBC 类型 |
| `@Value` | `FIELD` | `String value()` **必填** | 固定值列 / SQL 表达式 |
| `@Fetch` | `FIELD` | `String value()` **必填**、`boolean reuse() default true` | 子查询 SQL 与是否复用编译结果 |

## @Table / @View

```java
@Table("account")
public class Account { /* ... */ }

@View(Account.class)
public class AccountView { /* ... */ }
```

表类描述表结构，视图类描述本次需要的字段，见 [表类与视图类](/core/table-view)。

## @Id / @Column

```java
@Id
@Column(value = "id", jdbcType = Types.BIGINT)
private Long id;

@Column("tenant_id")   // 列名与属性名不同时显式指定
private Integer tenantId;

@Column                // 省略 value → 列名按驼峰转下划线推导
private Integer createTime;   // create_time
```

::: warning
- 表类字段**必须**标注 `@Column` 才会被注册为表字段（`DefaultTableFactory` 遇到无注解字段直接返回 `null`）。
- `@Column` **没有** `typeHandler` 属性，类型处理器由 `TypeHandlerFactory` 按字段类型选择，内置映射与自定义方式见[类型处理器](/reference/type-handler)。
:::

## @Value

```java
@View(Account.class)
public class AccountView {
    private Integer id;
    private String name;

    @Value("123")
    private String ap;

    @Value("now()")
    private Date queryTime;
}
```

`@Value` 字段会**参与** `@*` 的列推导：内容被解析成列表达式，别名取属性名。它不对应数据库列，插入/更新时也不会被写入。

## @Fetch

```java
@View(Account.class)
public class AccountWithDeptView {
    private Integer id;
    private Integer deptId;

    @Fetch("select name from dept where id=@?(deptId)")
    private String deptName;
}
```

`@Fetch` 上带有元注解 `@Processor(FetchActionProcessor.class)`，在结果集逐行遍历时执行子查询并回填字段，**不参与** `select` 列推导。

| 属性 | 默认 | 说明 |
| --- | --- | --- |
| `value` | 必填 | 子查询 SQL，内部可用 `@?(当前对象字段)` |
| `reuse` | `true` | 复用首次编译的 `MethodInfo`，提升性能 |

含 `@not` / `@non` / `@between` / `@foreach` 等动态条件时必须 `reuse = false`：

```java
@Fetch(value = "select name from dept where @not(id=@?(deptId))", reuse = false)
private String deptName;
```

详见 [字段拦截](/plugin/processor) 与 [字段映射规则](/core/mapping)。

## 已删除的注解

`@Ignore`、`@EasyFetch` 在 v1.4.0 已删除；「忽略字段」改由属性名匹配规则与 `static`/`final` 过滤实现。

## 相关

- [字段映射规则](/core/mapping)
- [Mapper 接口注解](/reference/annotations-mapper)
- [表与视图类](/core/table-view)
