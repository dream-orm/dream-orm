---
description: "@Table 表类与 @View 视图类的职责、字段注册规则与使用场景。"
---

# 表类与视图类

dream-orm 里有两个容易混淆但职责完全不同的类。

| 类型 | 注解 | 职责 |
| --- | --- | --- |
| 表类 | `@Table` | 描述**数据库表有哪些字段**，是全部映射关系的来源 |
| 视图类 | `@View(表类.class)` | 描述**本次操作需要哪些字段**，是查询结果的接收类型 |

## 表类

```java
import com.dream.system.annotation.Column;
import com.dream.system.annotation.Id;
import com.dream.system.annotation.Table;

@Table("account")
public class Account {
    @Id
    @Column("id")        private Integer id;
    @Column("name")      private String name;
    @Column("tenant_id") private Integer tenantId;
    @Column("del_flag")  private Integer delFlag;
    // getter / setter 省略
}
```

`@Table` 只有 `String value() default ""`，省略时按类名驼峰转下划线推导表名。

::: warning 表类字段必须标注 @Column
`DefaultTableFactory.getColumnInfo()` 遇到没有 `@Column` 的字段会直接返回 `null`，该字段**不会注册为表字段**。所以表类的每个数据库列都要写 `@Column`。
:::

`@Column` 只有两个属性：

| 属性 | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `value` | `String` | `""` | 列名；为空时按属性名驼峰转下划线推导 |
| `jdbcType` | `int` | `Types.NULL` | JDBC 类型，影响类型处理器选择 |

`@Id` 标注主键，可以标注多个字段形成复合主键。`@Column` 用于声明列名与 `jdbcType`，类型转换器由 `TypeHandlerFactory` 按字段 Java 类型和 JDBC 类型选择。

表类还被治理插件使用：多租户、逻辑删除、乐观锁的「开关」默认都会查 `TableInfo` 里是否存在对应列。

## 视图类

```java
import com.dream.system.annotation.Value;
import com.dream.system.annotation.View;

@View(Account.class)
public class AccountView {
    private Integer id;
    private String name;
    private Integer age;
    private String email;

    @Value("123")
    private String ap;   // 固定值列：常量表达式，别名为属性名
}
```

`@View` 只有一个必填属性 `Class<?> value()`，指向表类。

视图类**不需要**包含表的全部字段。框架遍历视图类字段，用属性名去 `TableInfo` 里查列：查得到就生成 `` `alias`.`column` AS `name` ``，查不到就跳过。因此列表页、编辑页各配一个视图是推荐做法，可以避免查询多余字段。

### 视图类不是「只能有表字段」

业务字段（如当前登录人、组内 ID 列表）直接放在视图类上没问题，只要名字不和表字段重名，它就不会进入 SQL。详见 [字段映射规则](/core/mapping)。

### 计算列与子查询

| 注解 | 行为 |
| --- | --- |
| `@Value("now()")` | 把 `value()` 当作 SQL 列表达式参与 `select`，`@*` 推导时也会包含它 |
| `@Fetch("select ...")` | **不参与** `select` 列推导，而是在结果集逐行遍历时执行子查询并回填字段 |

```java
@View(Account.class)
public class AccountWithDeptView {
    private Integer id;
    private Integer deptId;

    @Fetch("select name from dept where id=@arg(deptId)")
    private String deptName;
}
```

`@Fetch` 的属性是 `String value()` 与 `boolean reuse() default true`。SQL 中含 `@rm_empty` / `@rm_null` / `@between` / `@foreach` 等按参数动态计算的条件时必须设 `reuse = false`，否则第二次调用会沿用首次编译结果。见 [字段拦截](/plugin/processor)。

## 条件对象

条件对象不需要是实体，也不带 `@View`，框架只看字段上的注解：

```java
public class AccountCondition {
    @Conditional(value = ContainsCondition.class)
    private String name;

    @Conditional(value = InCondition.class)
    private List<Integer> age;

    @Conditional(value = BetweenCondition.class, column = "age")
    private Integer[] ages;
}
```

见 [条件与排序](/reference/conditions)。

## 继承、主键与 JDBC 类型

表类字段支持继承。`DefaultTableFactory` 会沿父类链收集字段，因此可以把公共字段放到基类：

```java
public abstract class BaseEntity {
    @Id
    @Column("id")
    private Long id;

    @Column("created_at")
    private LocalDateTime createdAt;

    @Column("updated_at")
    private LocalDateTime updatedAt;
}

@Table("account")
public class Account extends BaseEntity {
    @Column("name")
    private String name;
}
```

`Account` 仍会注册 `id`、`created_at`、`updated_at` 和 `name`。

多个 `@Id` 形成复合主键：

```java
@Table("account_role")
public class AccountRole {
    @Id
    @Column("account_id")
    private Long accountId;

    @Id
    @Column("role_id")
    private Long roleId;
}
```

`@Column.jdbcType` 用于明确 JDBC 类型：

```java
@Column(value = "payload", jdbcType = Types.BLOB)
private byte[] payload;
```

不指定时默认为 `Types.NULL`，框架根据 Java 字段类型选择 TypeHandler。

## 视图如何生成 SELECT

视图字段按以下顺序转为 SELECT 表达式：

1. `@Value` 字段：把注解内容解析成 SQL 表达式，使用属性名作为别名；
2. 普通字段：根据属性名查 `TableInfo`；
3. 匹配到表列：生成 `表别名.真实列名 AS 属性名`；
4. 匹配不到：忽略该字段。

例如：

```java
@View(Account.class)
public class AccountSummary {
    private Long id;
    private String name;

    @Value("concat('ID-',id)")
    private String displayCode;

    private String localCacheKey;
}
```

`@*()` 推导结果大致为：

```sql
SELECT
  `account`.`id` AS `id`,
  `account`.`name` AS `name`,
  concat('ID-',id) AS `displayCode`
FROM `account`
```

`localCacheKey` 不在表中，因此被忽略。

## 视图类与 Flex 投影

`@View` 主要服务于 `TemplateMapper` 和 `@*`。Flex 的 `select(account.id, ...)` 是显式列表，不会读取 `@View` 自动推导列。

如果需要同时保留模板和 Flex：

- 表类必须维护完整列映射；
- 每个页面返回类型可以单独建 View；
- Flex 字段与实际返回类型列名不一致时，使用 `as("属性名")`。

## 常见问题

### `TableFactory` 找不到表

确认：

- 类上有 `@Table`；
- 类所在包加入 `tablePackages`；
- `@View` 指向正确的表类；
- SQL 中的逻辑表名与 `@Table.value()` 一致。

### 视图字段没有查询出来

确认：

- 表类对应字段有 `@Column`；
- 视图属性名与表属性名一致；
- 或使用与表兼容的映射名称；
- `@Fetch` 字段需要目标对象提供无参构造和 setter。

### 为什么业务字段没有报错

视图字段在 `TableInfo` 中找不到列会被静默忽略。反过来，如果业务字段与表列同名，它会被当成表字段参与 SQL。

### `@Fetch` 为什么返回 null

检查子查询 SQL 中 `@arg(当前对象属性)` 是否能从当前结果对象读取，并确保字段提供 setter。

## 相关

- [字段映射规则](/core/mapping)
- [表与视图注解](/reference/annotations-model)
- [模板操作](/usage/template)
