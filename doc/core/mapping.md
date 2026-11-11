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

::: warning 与旧文档不同
早期资料写「表类里字段名与列名不同才需要 `@Column`，否则自动推导」——按 1.4.3 源码，**`@Column` 注解本身是必需的**，可省略的只是它的 `value`。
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

::: info 旧文档写「`@Value` / `@Fetch` 都不参与 `@*` 推导」，前半句与源码不符。`@Value("123")` 会真实出现在 select 列表里（hello-world 的 `AccountView.ap` 即是此用途）。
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

## 已删除的注解

| 旧写法 | 现状 |
| --- | --- |
| `@Ignore` | v1.4.0 已删除，源码中不存在 |
| `@EasyFetch` | v1.4.0 已删除 |
| `@FlexAPT` | 正确名称是 `@EnableFlexAPT` |
| `FlexChainMapper` | v1.4.0 已删除（flexchain） |
| `selectTree` / tree 查询 | v1.4.2 已删除 |

现在「忽略字段」靠的是：表类只注册带 `@Column` 的字段 + `static`/`final` 自动跳过 + 属性名匹配不上即忽略。

## 常见报错

| 现象 | 原因 |
| --- | --- |
| `TableFactory不存在表 xxx` | 实体类未被 `tablePackages` 扫描，或 `@Table` 名称与 SQL 中的表名不符 |
| 「属性 xxx，没有 setter 方法」 | 结果映射时列在目标类型上找不到对应 setter（JDBC 场景按列名与驼峰匹配） |
| `@*` 报「参数值 xx 未出现在操作表语句」 | `@*(表名)` 写的表没有出现在同一条 SQL 的 `from` / `join` 中 |
| 某个视图字段查不出值 | 属性名与表列名对不上，用 `@Column` 显式指定列名或改属性名 |

## 相关

- [表类与视图类](/core/table-view)
- [表与视图注解](/reference/annotations-model)
- [常见问题](/question/)
