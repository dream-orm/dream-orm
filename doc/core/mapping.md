---
description: "属性名匹配表字段的规则、@Column 列名推导、static/final 忽略、@Value 与 @Fetch 的差异。"
---

# 字段映射规则

这是使用 dream-orm 最容易踩坑的一条规则，务必先读。

> **框架按「属性名是否能在表字段中找到」决定该字段是否参与 SQL。找得到就映射，找不到就忽略。**

## 表类：注册哪些列

`DefaultTableFactory` 遍历表类的所有字段：

```java
Column columnAnnotation = field.getDeclaredAnnotation(Column.class);
if (columnAnnotation == null) return null;   // 没有 @Column，不注册
String column = columnAnnotation.value();
if (ObjectUtil.isNull(column)) {
    column = SystemUtil.camelToUnderline(field.getName());
}
```

于是：

| 情形 | 结果 |
| --- | --- |
| 字段带 `@Column("tenant_id")` | 注册为列 `tenant_id` |
| 字段带 `@Column` 但不写 value | 列名 = 属性名驼峰转下划线，如 `createTime` → `create_time` |
| 字段**没有** `@Column` | **不注册**，该字段不是数据库列 |
| 类上的 `@Table` 不写 value | 表名 = 类名驼峰转下划线 |

`columnInfoMap` 同时以**属性名**和**列名**为 key 存同一列，所以按任一名称都能查到。

::: warning 注解要求
表类字段必须标注 `@Column`，可省略的只是它的 `value`。未标注 `@Column` 的字段不会注册为数据库列。
:::

## 视图类 / 条件对象：按名字匹配

`@*()` 推导查询列时，`StarInvoker.getQueryFromBean()` 遍历结果类型的字段：

1. `static` / `final` 字段通过 `SystemUtil.ignoreField()` 跳过；
2. 带 `@Value` 的字段：把 `value()` 解析成列表达式，别名取属性名；
3. 其他字段：用**属性名**去 `TableInfo.getColumnInfo(fieldName)` 查列；
4. 查得到 → 生成 `` `alias`.`column` AS `name` ``；查不到 → 跳过。

`@Fetch` 字段不在 `StarInvoker` 的处理范围里，它走 `FetchActionProcessor`（`LoopAction`），在结果集逐行遍历时执行子查询并回填。

| 注解 | 是否参与 `@*` 列推导 | 生效时机 |
| --- | --- | --- |
| `@Value` | **是**（作为常量/SQL 表达式列） | 编译 SQL 时 |
| `@Fetch` | 否 | 结果集映射时逐行执行 |

::: info
`@Value("123")` 会作为常量或 SQL 表达式列出现在 `@*` 推导出的 select 列表中；`@Fetch` 字段不参与列推导。
:::

## 可以放心放业务字段

视图类、条件对象、BO 上都可以直接挂业务字段，比如「组内坐席 id 列表」「当前登录人」——只要名字不与表字段重名，它就不会进入 SQL，也不需要任何「忽略注解」。

```java
@View(Account.class)
public class AccountListVo {
    private Integer id;
    private String name;
    private List<Long> agentIds;   // 业务字段：表里没有 agent_ids / agentIds 列，自动忽略
}
```

**反过来就是坑**：如果业务字段名恰好和某个表字段同名，它会被当成表字段参与 SQL。

```java
// 表里已有 del_flag 列 → delFlag 会被映射，别把它当纯业务开关用
private Integer delFlag;
```

## 常见报错

| 现象 | 原因 |
| --- | --- |
| `TableFactory不存在表 xxx` | 实体类未被 `tablePackages` 扫描，或 `@Table` 名称与 SQL 中的表名不符 |
| 「属性 xxx，没有 setter 方法」 | 结果映射时列在目标类型上找不到对应 setter（JDBC 场景按列名与驼峰匹配） |
| `@*` 报「参数值 xx 未出现在操作表语句」 | `@*(表名)` 写的表没有出现在同一条 SQL 的 `from` / `join` 中 |
| 某个视图字段查不出值 | 属性名与表列名对不上，用 `@Column` 显式指定列名或改属性名 |

## 端到端映射示例

### 表类

```java
@Table("account")
public class Account {
    @Id
    @Column("id")
    private Long id;

    @Column("display_name")
    private String displayName;

    @Column("created_at")
    private LocalDateTime createdAt;
}
```

`TableInfo` 可以使用以下两种键找到同一列：

```text
displayName -> ColumnInfo(column = "display_name")
display_name -> ColumnInfo(column = "display_name", name = "displayName")
```

### 结果视图

```java
@View(Account.class)
public class AccountView {
    private Long id;
    private String displayName;

    @Value("date_format(created_at,'%Y-%m-%d')")
    private String createdDate;

    private String selected;
}
```

`@*()` 推导：

```sql
SELECT
  `account`.`id` AS `id`,
  `account`.`display_name` AS `displayName`,
  date_format(created_at,'%Y-%m-%d') AS `createdDate`
FROM `account`
```

`selected` 不在表中，不进入 SQL。

### 条件对象

```java
public class AccountCondition {
    @Conditional(EqCondition.class)
    private String displayName;

    @Conditional(GeqCondition.class)
    private LocalDateTime createdAt;
}
```

条件对象按属性名 `displayName` 查 `TableInfo`，最终使用真实列 `display_name`：

```sql
WHERE `display_name`=? AND `created_at`>=?
```

## 不同入口的映射差异

### Mapper + `@*`

`@*()` 使用返回类型字段和 `TableInfo` 推导列，并读取 `@Value`：

```sql
select @*() from account where id=@arg(id)
```

### TemplateMapper

结果类型字段通过 `TableInfo` 映射：

- 普通字段查列；
- `@Value` 参与投影；
- `@Fetch` 在结果映射阶段执行。

### FlexMapper

Flex 显式指定投影，不自动读取 `@View`：

```java
select(account.id, account.display_name.as("displayName"))
```

结果仍按数据库返回列标签映射到 Java 属性。

### JdbcMapper

原始 SQL 结果由 `BeanPropertyRowMapping` 映射：

1. 结果表名能查 `TableInfo` 时，按表元数据找属性名；
2. 查不到表元数据时，按列标签找 setter；
3. 仍未找到时，把下划线列标签转成驼峰名再找 setter。

自定义 SQL 可以通过别名保证映射：

```sql
select display_name as displayName from account
```

## 属性名、列名与别名

```text
Java 属性名        displayName
@Column 列名       display_name
SQL AS 别名        displayName
DBMS 原始列标签    display_name
```

推荐保持：

- 数据库使用 snake_case；
- Java 属性使用 camelCase；
- Flex/JDBC 手写投影时，用 `as` 让别名与 Java 属性一致。

## 相关

- [表类与视图类](/core/table-view)
- [表与视图注解](/reference/annotations-model)
- [常见问题](/question/)
