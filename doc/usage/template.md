---
description: "TemplateMapper 完整教程：表/视图模型、17 个方法、条件注解、排序、分页、校验、包装与主键策略。"
---

# 模板操作

`TemplateMapper` 面向**单表 CRUD**。调用方不写 SQL，而是提供：

- 表类：描述数据库表和列；
- 视图类：描述查询接收字段；
- 条件对象：通过注解描述 WHERE；
- 写入对象：通过注解触发校验和填充。

适合：

- 按主键增删改查；
- 单表条件查询和分页；
- 数据校验、默认值填充和主键策略；
- 不希望编写 SQL 或链式表达式的场景。

复杂 JOIN、UNION、子查询和窗口查询应使用 [链式操作 Flex](/usage/flex) 或 Mapper。

## 1. 表类与视图类

### 1.1 表类

```java
@Table("account")
public class Account {
    @Id
    @Column("id")
    private Long id;

    @Column("name")
    private String name;

    @Column("age")
    private Integer age;

    @Column("status")
    private Integer status;

    public Account() {
    }

    // getter / setter
}
```

表类必须满足：

- 类上有 `@Table`；
- 数据库列字段标有 `@Column`；
- 主键字段标有 `@Id`；
- 结果映射字段提供 getter / setter 或无参构造。

多个字段可以同时标注 `@Id`，形成复合主键。

### 1.2 视图类

```java
@View(Account.class)
public class AccountView {
    private Long id;
    private String name;
    private Integer age;

    @Value("upper(name)")
    private String upperName;

    // getter / setter
}
```

`TemplateMapper` 查询按视图类字段生成 SELECT 列：

- 字段名匹配表列时查询对应数据库列；
- 不存在的字段不会进入 SQL，可作为业务字段；
- `@Value` 字段生成计算列；
- `@Fetch` 字段在结果映射阶段执行关联查询，不进入当前 SELECT。

详细规则见 [表类与视图类](/core/table-view) 和 [字段映射规则](/core/mapping)。

## 2. 初始化

Spring Boot starter 自动注册 `TemplateMapper`：

```java
@Autowired
private TemplateMapper templateMapper;
```

无容器环境：

```java
DefaultDriveFactory factory = new DefaultDriveFactory(
        dataSource,
        Arrays.asList("com.example.demo.domain"),
        Arrays.asList("com.example.demo.mapper")
);

TemplateMapper templateMapper = factory.templateMapper();
```

也可以直接构造：

```java
TemplateMapper templateMapper = new DefaultTemplateMapper(
        sessionTemplate,
        sequence
);
```

## 3. TemplateMapper 方法全集

接口：`com.dream.template.mapper.TemplateMapper`

| 方法 | 返回 | 行为 |
| --- | --- | --- |
| `<T> T selectById(Class<T>, Object id)` | `T` | 按全部主键列查询 |
| `<T> List<T> selectByIds(Class<T>, Collection<?>)` | `List<T>` | 按主键集合查询；空集合返回空列表 |
| `<T> T selectOne(Class<T>, Object condition)` | `T` | 条件查询一条；无结果 null，多行抛异常 |
| `<T> List<T> selectList(Class<T>, Object condition)` | `List<T>` | 条件查询集合 |
| `<T> Page<T> selectPage(Class<T>, Object condition, Page)` | `Page<T>` | 条件分页和总数统计 |
| `Integer selectCount(Class<?>, Object condition)` | `Integer` | 条件统计数量 |
| `int insert(Object view)` | `int` | 插入，不返回主键 |
| `Object insertFetchKey(Object view)` | `Object` | 插入并回填主键，返回主键值 |
| `List<Object> batchInsert(Collection<?>)` | `List<Object>` | 批量插入；空集合返回空列表 |
| `int updateById(Object view)` | `int` | 按主键更新全部非主键列 |
| `int updateNonNullById(Object view)` | `int` | 按主键只更新非 null 列 |
| `List<Object> batchUpdateById(Collection<?>)` | `List<Object>` | 批量全量更新；空集合返回空列表 |
| `int deleteById(Class<?>, Object id)` | `int` | 按主键删除 |
| `int deleteByIds(Class<?>, Collection<?>)` | `int` | 按主键集合删除；空集合返回 0 |
| `int delete(Object view)` | `int` | 按对象主键删除，并在执行前校验对象 |
| `boolean existById(Class<?>, Object id)` | `boolean` | 主键是否存在 |
| `boolean exist(Class<?>, Object condition)` | `boolean` | 条件是否存在 |

## 4. 按主键查询

单主键：

```java
AccountView account = templateMapper.selectById(AccountView.class, 100L);
```

复合主键：

```java
@Table("order_item")
public class OrderItem {
    @Id
    @Column("order_id")
    private Long orderId;

    @Id
    @Column("item_id")
    private Long itemId;
}
```

复合主键查询参数传入包含主键属性的对象：

```java
OrderItem key = new OrderItem();
key.setOrderId(10L);
key.setItemId(20L);
OrderItem item = templateMapper.selectById(OrderItem.class, key);
```

主键集合查询：

```java
List<AccountView> accounts =
        templateMapper.selectByIds(AccountView.class, ids);
```

`ids` 为 null 或空集合时返回空列表，不执行 SQL。

## 5. 条件对象

条件对象不需要是实体，也不需要 `@View`。框架扫描字段上的 `@Conditional`：

```java
public class AccountCondition {
    @Conditional(value = ContainsCondition.class)
    private String name;

    @Conditional(value = InCondition.class)
    private List<Long> ids;

    @Conditional(value = BetweenCondition.class, column = "age")
    private Integer[] ages;

    @Sort(value = Order.DESC, column = "id")
    private String sort;
}
```

调用：

```java
AccountCondition condition = new AccountCondition();
condition.setName("Alice");
condition.setAges(new Integer[]{18, 30});

List<AccountView> rows =
        templateMapper.selectList(AccountView.class, condition);
```

## 6. @Conditional

| 属性 | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `value` | `Class<? extends Condition>` | 必填 | 条件实现 |
| `column` | `String` | `""` | 列名或属性名；为空时使用当前字段名 |
| `nullFlag` | `boolean` | `true` | 参数为空时是否过滤条件 |
| `or` | `boolean` | `false` | 当前条件是否与其他 OR 条件组成括号组 |

### 6.1 空值过滤

`nullFlag = true`：

```java
@Conditional(value = EqCondition.class)
private Integer status;
```

当字段为 null 时，该条件不生成。

需要允许 null 条件参与时：

```java
@Conditional(value = NullCondition.class, nullFlag = false)
private String ignored;
```

集合条件需要在业务代码中阻止空集合，避免生成 `IN ()`。

### 6.2 AND 与 OR 分组

```java
public class AccountCondition {
    @Conditional(value = EqCondition.class)
    private Integer status;

    @Conditional(value = ContainsCondition.class, or = true)
    private String name;

    @Conditional(value = EqCondition.class, or = true)
    private String code;
}
```

`or = true` 的条件会组成一个 OR 括号组，默认 AND 条件再与这个组进行 AND 组合：

```sql
WHERE (`name` LIKE ... OR `code` = ?) AND `status` = ?
```

## 7. 内置条件类

| 条件 | 适用字段 |
| --- | --- |
| `EqCondition` | 等于 |
| `NeqCondition` | 不等于 |
| `GtCondition` / `GeqCondition` | 大于 / 大于等于 |
| `LtCondition` / `LeqCondition` | 小于 / 小于等于 |
| `InCondition` / `NotInCondition` | 集合或数组 |
| `BetweenCondition` | 长度为 2 的集合或数组 |
| `ContainsCondition` | `%value%` |
| `StartWithCondition` | `value%` |
| `EndWithCondition` | `%value` |
| `InStrCondition` | `FIND_IN_SET` |
| `NullCondition` | 字段 IS NULL |
| `NotNullCondition` | 字段 IS NOT NULL |

完整说明与自定义 Condition 示例见 [条件与排序](/reference/conditions)。

## 8. 固定排序

```java
public class AccountCondition {
    @Sort(value = Order.DESC, column = "id")
    private String sort;
}
```

一个条件对象中可以有多个 `@Sort` 字段，框架生成：

```sql
ORDER BY ... DESC
```

该排序属于条件对象类型，不属于查询视图类型。

## 9. 单条查询、列表与计数

### 9.1 selectOne

```java
AccountView account = templateMapper.selectOne(
        AccountView.class,
        condition
);
```

语义：

- 无结果：返回 null；
- 恰好一行：返回对象；
- 超过一行：抛 `DreamRunTimeException`。

### 9.2 selectList

```java
List<AccountView> rows =
        templateMapper.selectList(AccountView.class, condition);
```

### 9.3 selectCount

```java
Integer total =
        templateMapper.selectCount(AccountView.class, condition);
```

`selectCount` 只生成 `COUNT(*)`，忽略条件对象上的 `@Sort`。

## 10. 分页

```java
Page<AccountView> page = templateMapper.selectPage(
        AccountView.class,
        condition,
        new Page<>(1, 20)
);

long total = page.getTotal();
Collection<AccountView> rows = page.getRows();
```

`Page` 参数在 `TemplateMapper` 中是原始类型 `Page`，返回传入的同一个对象。

传入 null 时会创建默认分页对象并返回该对象：

```java
Page<AccountView> page =
        templateMapper.selectPage(AccountView.class, condition, null);
```

分页和统计原理见 [分页](/core/page)。

## 11. 条件是否存在

```java
boolean exists = templateMapper.exist(
        AccountView.class,
        condition
);
```

`exist` 生成最小化查询并限制一条结果，不承担 `selectOne` 的多行检查语义。

## 12. 插入

### 12.1 普通插入

```java
AccountEditView view = new AccountEditView();
view.setName("Alice");
view.setAge(28);

int rows = templateMapper.insert(view);
```

### 12.2 插入并回填主键

```java
Object id = templateMapper.insertFetchKey(view);
```

与插入有关的主键策略由 `Sequence` 决定：

- 自增主键：数据库生成，执行后从 JDBC 生成键回填；
- 自定义主键：执行前生成；
- `insert` 使用 `NoFetchKeySequence`，不回写对象；
- `insertFetchKey` 使用 `FetchKeySequence`，回写对象并返回主键。

完整说明见 [主键与主键策略](/core/sequence)。

## 13. 更新

### 13.1 全量更新

```java
view.setId(100L);
view.setName("Alice");
view.setAge(null);

int rows = templateMapper.updateById(view);
```

`updateById` 生成所有非主键字段的 SET 项，null 也会更新为 NULL。

### 13.2 非空更新

```java
int rows = templateMapper.updateNonNullById(view);
```

`updateNonNullById` 使用 `@rm_null` 包装 SET 子句，只保留非 null 字段。

### 13.3 至少设置一个更新字段

如果所有非主键字段都为 null：

- `updateById` 仍会把它们写成 NULL；
- `updateNonNullById` 会导致 SET 子句为空时被动态处理器裁剪，业务层应保证至少有一个有效字段。

## 14. 删除

```java
int rows = templateMapper.deleteById(AccountView.class, 100L);
int rows = templateMapper.deleteByIds(AccountView.class, ids);
```

按对象主键删除：

```java
view.setId(100L);
int rows = templateMapper.delete(view);
```

`delete(Object view)` 会先执行字段校验。当前唯一性校验 `@NotExist` 只在 INSERT 前生效，不会在删除时错误检查“值不存在”。

## 15. 批量操作

### 15.1 批量插入

```java
List<Object> result = templateMapper.batchInsert(views);
```

空集合返回空列表。

### 15.2 批量更新

```java
List<Object> result = templateMapper.batchUpdateById(views);
```

批量更新按主键执行，并使用与 `updateById` 相同的全量 SET 结构。

## 16. 校验

写入对象字段上的校验注解会在 SQL 执行前运行：

```java
@View(Account.class)
public class AccountEditView {
    @NotNull(msg = "主键不能为空")
    private Long id;

    @NotBlank(msg = "名称不能为空")
    @Length(msg = "名称长度为1到20", min = 1, max = 20)
    private String name;

    @Range(msg = "年龄范围为0到120", min = 0, max = 120)
    private Integer age;
}
```

内置校验：

```text
@NotNull  @Null  @NotBlank  @Length  @Size
@Min  @Max  @Range  @Pattern
@AssertTrue  @AssertFalse  @NotExist
```

规则：

- 校验失败抛 `ValidatedRunTimeException`，消息为 `msg()`；
- `@Min`、`@Max`、`@Range` 支持任意 `Number` 实现；
- `@NotExist` 只在 INSERT 前执行；
- `@NotExist` 查询失败说明待插入值已存在。

完整说明见 [数据填充与校验](/reference/validation)。

## 17. 默认值与包装

```java
@View(Account.class)
public class AccountEditView {
    @Wrap("0")
    private Integer delFlag;

    @Wrap(wrapper = CurrentUserWrapper.class, wrapType = WrapType.INSERT)
    private Long createBy;

    @Wrap(wrapper = CurrentTimeWrapper.class, wrapType = WrapType.INSERT_UPDATE)
    private Date updateTime;
}
```

`@Wrap`：

| 属性 | 默认值 | 说明 |
| --- | --- | --- |
| `wrapper` | `DefaultWrapper.class` | 值包装器 |
| `wrapType` | `INSERT_UPDATE` | `NONE` / `INSERT` / `UPDATE` / `INSERT_UPDATE` |
| `value` | `""` | 传给 Wrapper 的参数 |

`DefaultWrapper` 在字段原有值为 null 时，将 `value` 转为字段类型并写入。

## 18. 完整示例

```java
public class AccountCondition {
    @Conditional(value = EqCondition.class)
    private Integer status;

    @Conditional(value = ContainsCondition.class, or = true)
    private String name;

    @Conditional(value = EqCondition.class, or = true)
    private String code;

    @Sort(value = Order.DESC, column = "id")
    private String sort;
}

AccountCondition condition = new AccountCondition();
condition.setStatus(1);
condition.setName("Alice");

List<AccountView> rows =
        templateMapper.selectList(AccountView.class, condition);

Page<AccountView> page =
        templateMapper.selectPage(AccountView.class, condition, new Page<>(1, 20));

Integer total =
        templateMapper.selectCount(AccountView.class, condition);

AccountEditView view = new AccountEditView();
view.setName("Bob");
view.setAge(30);
Object id = templateMapper.insertFetchKey(view);

AccountEditView update = new AccountEditView();
update.setId((Long) id);
update.setAge(31);
templateMapper.updateNonNullById(update);

templateMapper.deleteById(AccountEditView.class, id);
```

## 19. 常见问题

### 为什么条件字段没有参与查询

检查：

- 字段是否有 `@Conditional`；
- `nullFlag=true` 时字段值是否为 null；
- `InCondition` / `BetweenCondition` 字段类型是否正确；
- 列名是否存在于 `TableInfo`。

### 为什么多个条件生成了 `OR` 括号组

`@Conditional(or = true)` 的条件会合并为一个 OR 组，其余条件按 AND 与该组组合。

### 为什么 `selectOne` 报错

查询结果超过一条会抛 `DreamRunTimeException`。需要多行结果时使用 `selectList`。

### 为什么 `updateNonNullById` 没有更新字段

该字段值为 null，被 `@rm_null` 动态条件消去。

### 为什么 `@NotExist` 在 UPDATE 不生效

当前版本定义它只在 INSERT 前执行。UPDATE 排除当前主键的唯一性校验需要额外交互语义，不在该注解支持范围内。

### 为什么复杂 JOIN 不能通过 TemplateMapper 表达

模板操作专注于单表 CRUD。多表复杂查询应使用 [链式操作 Flex](/usage/flex) 或 [Mapper 接口操作](/usage/mapper)。

## 相关

- [IService 业务层](/usage/service)
- [条件与排序](/reference/conditions)
- [数据填充与校验](/reference/validation)
- [主键与主键策略](/core/sequence)
- [表类与视图类](/core/table-view)
- [分页](/core/page)
