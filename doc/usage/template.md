---
description: "TemplateMapper 全部方法、条件对象、校验与填充在模板操作中的作用。"
---

# 模板操作

模板操作不需要写 SQL：表类、视图类、条件对象上的注解就是「模板」，由框架推导 select / insert / update / delete 语句。这是单表 CRUD 最省事的方式。

## TemplateMapper 方法一览

接口 `com.dream.template.mapper.TemplateMapper`，共 17 个方法：

| 方法 | 返回 | 说明 |
| --- | --- | --- |
| `<T> T selectById(Class<T> type, Object id)` | `T` | 按主键查询一条 |
| `<T> List<T> selectByIds(Class<T> type, Collection<?> idList)` | `List<T>` | 按主键集合查询 |
| `<T> T selectOne(Class<T> type, Object conditionObject)` | `T` | 按条件对象查询一条 |
| `<T> List<T> selectList(Class<T> type, Object conditionObject)` | `List<T>` | 按条件对象查询集合 |
| `<T> Page<T> selectPage(Class<T> type, Object conditionObject, Page page)` | `Page<T>` | 按条件对象分页 |
| `Integer selectCount(Class<?> type, Object conditionObject)` | `Integer` | 统计数量 |
| `int insert(Object view)` | `int` | 插入，不回填主键 |
| `Object insertFetchKey(Object view)` | `Object` | 插入并回填主键 |
| `List<Object> batchInsert(Collection<?> viewList)` | `List<Object>` | 批量插入 |
| `int updateById(Object view)` | `int` | 按主键全量更新 |
| `int updateNonById(Object view)` | `int` | 按主键更新非空字段 |
| `List<Object> batchUpdateById(Collection<?> viewList)` | `List<Object>` | 批量更新 |
| `int deleteById(Class<?> type, Object id)` | `int` | 按主键删除 |
| `int deleteByIds(Class<?> type, Collection<?> idList)` | `int` | 按主键集合删除 |
| `int delete(Object view)` | `int` | 按对象主键删除，可同时执行校验 |
| `boolean existById(Class<?> type, Object id)` | `boolean` | 主键是否存在 |
| `boolean exist(Class<?> type, Object conditionObject)` | `boolean` | 条件是否存在 |

::: info
`selectPage` 的第三个参数是**原始类型** `Page`，返回的是传入的同一个对象（`setRows` 后返回）。`IService` 层才使用 `Page<ListView>` 的泛型签名，别把两层搞混。
:::

## 条件对象

```java
public class AccountCondition {
    @Conditional(value = ContainsCondition.class)
    private String name;

    @Conditional(value = InCondition.class)
    private List<Integer> age;

    @Conditional(value = BetweenCondition.class, column = "age")
    private Integer[] ages;

    @Sort(value = Order.DESC, column = "id")
    private String sort;
}
```

```java
List<AccountView> list = templateMapper.selectList(AccountView.class, new AccountCondition());
Page<AccountView> page = templateMapper.selectPage(AccountView.class, condition, new Page<>(1, 10));
```

`nullFlag` 默认为 `true`：参数为空时该条件不参与拼接；`or = true` 时条件以 `or` 连接成括号组。内置 15 个条件类见 [条件与排序](/reference/conditions)。

## 校验与填充

模板操作（含 `IService`）会在插入 / 更新 / 删除前自动执行字段校验与值填充：

```java
@View(Account.class)
public class ValidatedAccountView {
    @NotNull(msg = "主键不能为空")
    private Integer id;

    @NotBlank(msg = "名称不能为空")
    @Length(msg = "名称长度必须在 1-6 之间", min = 1, max = 6)
    private String name;

    @Wrap("0")   // DefaultWrapper：值为 null 时填入 "0"
    private Integer delFlag;
}
```

- 12 个内置校验注解 + `@Validated` 自定义机制，见 [数据填充与校验](/reference/validation)
- `@Wrap` 的属性是 `wrapper` / `wrapType` / `value`，见同页

::: warning 旧文档里的坑
`@Unique` 已更名 `@NotExist`；`ZeroWrapper` / `UserWrapper` / `DateWrapper` 在源码中不存在；`@Wrap` 的属性也不是 `type()`。按上面的属性名写。
:::

## 不使用容器时

可以直接 new 一个实现，便于单测：

```java
TemplateMapper templateMapper = new DefaultTemplateMapper(sessionTemplate, sequence);
```

## 相关

- [IService 业务层](/usage/service)
- [条件与排序](/reference/conditions)
- [数据填充与校验](/reference/validation)
- [主键与主键策略](/core/sequence)
