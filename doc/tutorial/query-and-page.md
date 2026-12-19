---
description: "条件查询与分页教程：使用 @Conditional、@Sort 和 Page 完成多条件账号搜索、排序和性能排查。"
---

# 条件查询与分页

这一篇在[账号管理 CRUD](/tutorial/account-crud)的基础上实现账号列表页。目标不是拼接一条越来越长的 SQL，而是把每个可选筛选项声明在查询对象上，让框架根据实际传入的值生成条件。

最终支持：

- 按名称或邮箱模糊搜索；
- 按启用状态精确筛选；
- 按最小年龄、最大年龄筛选；
- 按创建时间区间筛选；
- 按 ID 倒序稳定分页；
- 同时返回当前页数据和总记录数。

## 1. 定义查询对象

```java
package com.example.account.domain;

import com.dream.template.annotation.Conditional;
import com.dream.template.annotation.Sort;
import com.dream.template.annotation.Order;
import com.dream.template.condition.BetweenCondition;
import com.dream.template.condition.ContainsCondition;
import com.dream.template.condition.EqCondition;
import com.dream.template.condition.GeqCondition;
import com.dream.template.condition.LeqCondition;

import java.time.LocalDateTime;

public class AccountQuery {
    @Conditional(EqCondition.class)
    private Integer status;

    @Conditional(value = ContainsCondition.class, or = true)
    private String name;

    @Conditional(value = ContainsCondition.class, or = true)
    private String email;

    @Conditional(value = GeqCondition.class, column = "age")
    private Integer minAge;

    @Conditional(value = LeqCondition.class, column = "age")
    private Integer maxAge;

    @Conditional(value = BetweenCondition.class, column = "created_at")
    private LocalDateTime[] createdAt;

    /**
     * 固定按主键倒序。字段值不会用于拼接 SQL。
     */
    @Sort(value = Order.DESC, column = "id")
    private String fixedSort;

    // getter / setter 省略
}
```

这个对象不需要加 `@View`，也不对应表类。框架只扫描其中的 `@Conditional` 与 `@Sort`。

### 每类条件的职责

| 注解 | 对应字段 | 生成条件 |
| --- | --- | --- |
| `EqCondition` | `status` | `status = ?` |
| `ContainsCondition` | `name`、`email` | `name like concat('%',?,'%')` 等 |
| `GeqCondition` | `minAge` | `age >= ?` |
| `LeqCondition` | `maxAge` | `age <= ?` |
| `BetweenCondition` | `createdAt` | `created_at between ? and ?` |
| `Sort` | `fixedSort` | `order by id desc` |

`minAge` 与数据库列 `age` 名称不同，因此要在注解中显式指定列：

```java
@Conditional(value = GeqCondition.class, column = "age")
private Integer minAge;
```

查询对象中凡是 Java 属性名与表字段名不同的情况，都应使用这种写法。

## 2. 可选条件如何消失

`@Conditional.nullFlag` 默认为 `true`。当属性值为 `null` 或空字符串时，该条件不进入 SQL。

例如只设置状态：

```java
AccountQuery query = new AccountQuery();
query.setStatus(1);
```

生成条件等价于：

```sql
where `status` = ?
```

名称和邮箱都没有值时，不会被拼成：

```sql
where (`name` like ... or `email` like ...) and `status` = ?
```

如果名称、邮箱与状态都有值，则生成：

```sql
where (`name` like concat('%',?,'%')
       or `email` like concat('%',?,'%'))
  and `status` = ?
```

`or = true` 的字段会先组成一个括号组，再与其它条件按 AND 连接。这解决了搜索框“名称或邮箱任一匹配”的需求，又不会让 OR 破坏状态条件。

::: warning 集合类型需要先判空
`nullFlag` 只过滤 `null` 和空字符串，不会把空集合当成空值。使用 `InCondition`、`NotInCondition` 或 `BetweenCondition` 前，应先保证集合数量符合要求。
:::

## 3. 实现分页服务

在 `AccountApplicationService` 中加入搜索方法：

```java
public Page<AccountListView> search(
        AccountQuery query,
        int pageNum,
        int pageSize
) {
    int safePageNum = Math.max(pageNum, 1);
    int safePageSize = Math.min(Math.max(pageSize, 1), 100);

    return templateMapper.selectPage(
            AccountListView.class,
            query == null ? new AccountQuery() : query,
            new Page<>(safePageNum, safePageSize)
    );
}
```

这里限制最大每页数量，防止外部请求一次读取过多数据。分页限制属于业务边界，不应依赖前端传入的值。

调用：

```java
AccountQuery query = new AccountQuery();
query.setStatus(1);
query.setName("ali");
query.setMinAge(18);
query.setMaxAge(40);

Page<AccountListView> page =
        accountService.search(query, 1, 20);

long total = page.getTotal();
Collection<AccountListView> rows = page.getRows();
```

返回的 `Page` 包含：

| 方法 | 含义 |
| --- | --- |
| `getPageNum()` | 当前页码，从 1 开始 |
| `getPageSize()` | 每页数量 |
| `getTotal()` | 符合条件的总记录数 |
| `getRows()` | 当前页结果集合 |
| `getStartRow()` | 当前页对应的起始行偏移 |

注意 `getRows()` 返回的是 `Collection`。如果后续必须使用 `List` 的索引访问，应在业务层明确复制一份，而不是直接强制转换。

## 4. 创建时间区间

时间区间字段必须传入两个边界值：

```java
LocalDateTime from = LocalDateTime.of(2026, 1, 1, 0, 0);
LocalDateTime to = LocalDateTime.of(2026, 2, 1, 0, 0);

query.setCreatedAt(new LocalDateTime[]{from, to});
```

生成条件：

```sql
`created_at` between ? and ?
```

数组长度为 2。不要传入空数组、只含一个元素的数组或 `null` 数组；没有时间筛选需求时，直接把字段保持为 `null`。

## 5. 稳定排序

分页查询使用固定顺序非常重要。只按状态或年龄排序时，相同值可能跨页出现重复或遗漏。示例通过 `@Sort` 固定按主键倒序，再让业务条件收窄结果。

`@Sort` 的 `column` 只接受代码内定义的列名或受信任表达式，不要把请求参数直接写进 `column`。当前注解表达固定排序；需要让用户选择多个白名单排序项时，应在业务层将枚举转换成预先声明的查询类型，或使用 `FlexMapper` 构建查询。

## 6. 先用数量查询验证条件

排查列表页问题时，先只查询数量，可以快速判断是条件问题还是结果映射问题：

```java
Integer count = templateMapper.selectCount(
        AccountListView.class,
        query
);
```

如果数量正确但列表字段缺失，检查 `AccountListView`；如果数量不正确，检查条件对象和 `DebugListener` 输出的参数顺序。

## 7. 查看最终 SQL 与参数

开发期打开 `DebugListener` 后，重点检查三项：

1. WHERE 中出现了哪些条件；
2. `?` 与参数数组的顺序是否一致；
3. 分页数据 SQL 和 COUNT SQL 是否使用同一组条件。

例如名称与状态同时存在时，输出应体现名称模糊条件、状态条件和排序。最终 SQL 由方言翻译得到，不同数据库的 LIMIT 或 ROWS 语法会不同。

## 8. 查询性能与安全建议

### 只开放需要的筛选项

查询对象由应用代码定义，不要根据客户端传入的字段名动态添加任意列条件。把所有允许搜索的字段声明出来，既能得到明确的索引设计，也能避免意外读取不该暴露的列。

### 注意前置模糊查询

`ContainsCondition` 生成 `%关键字%`。这种写法通常无法直接利用普通 B-Tree 索引，数据量大时应结合业务提供前缀搜索、专用搜索引擎或额外的检索字段。框架内置的 `StartWithCondition` 可以作为前缀匹配方案。

### 给真实筛选字段建索引

演示表只按租户和状态建立了索引。生产查询如果长期按创建时间筛选，应根据实际执行计划补充组合索引，并用真实数据验证。

### 参数始终走预编译

这里的名称、邮箱、年龄和日期都通过注解生成预编译参数，不应手工改成 `@rep`。`@rep` 会直接拼接 SQL，只可用于代码内确认过的表名或排序表达式。

### 分页必须有稳定顺序

至少增加一个唯一字段作为最终排序项，例如 `id desc`。只按非唯一字段排序时，数据库返回顺序可能随执行计划变化。

## 9. 常见问题

| 现象 | 原因与处理 |
| --- | --- |
| 传入空字符串后仍生成条件 | 检查字段是否设置了 `nullFlag = false` |
| 名称和邮箱条件没有括号 | 两个字段都需要 `or = true` |
| 年龄下限没有映射到 `age` | 在 `@Conditional` 上显式写 `column = "age"` |
| 时间条件参数类型异常 | `BetweenCondition` 需要包含两个边界的集合或数组 |
| 总数比列表大很多 | COUNT 与数据 SQL 使用同组条件，通常是数据加载或权限过滤差异，以监听器输出为准 |
| 翻页出现重复记录 | 排序字段不唯一，增加主键作为最终排序项 |

## 10. 动手练习

尝试在不写 SQL 的前提下完成：

1. 新增 `ids` 字段，使用 `InCondition` 查询指定一批账号；
2. 只允许传入 `id`、`createdAt`、`status` 三种预定义排序；
3. 为筛选后的结果增加“数量不超过 5 条时才返回，否则抛业务异常”的规则。

下一节会在同一套查询上启用[多租户和逻辑删除](/tutorial/tenant-and-logic-delete)，观察插件如何统一改写这些 SQL。

相关参考：

- [条件与排序](/reference/conditions)
- [分页](/core/page)
- [模板操作](/usage/template)
