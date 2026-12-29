---
description: "Page 对象、四种分页入口、PageInject / PageHandler / PageAction 的实现原理与常见坑。"
---

# 分页

分页对象是 `com.dream.system.config.Page<E>`（在 `dream-orm-system` 模块）：

```java
public class Page<E> {
    private int pageNum;
    private int pageSize;
    private long total;
    private Collection<E> rows;

    public Page()                              { this(1, Integer.MAX_VALUE); }
    public Page(int pageNum, int pageSize)     { ... }
    public Page(int pageNum, int pageSize, long total) { ... }

    public long getStartRow() { return (pageNum - 1) * pageSize; }
}
```

分页不依赖数据库方言字符串拼接，而是由 `PageInject` 在抽象树上挂分页节点、`PageHandler` 在渲染阶段改写。

## 四种分页入口

### ① 模板分页

```java
Page<AccountView> page = templateMapper.selectPage(
        AccountView.class, new AccountCondition(), new Page<>(1, 10));

long total = page.getTotal();
Collection<AccountView> rows = page.getRows();
```

`TemplateMapper.selectPage` 的签名是 `<T> Page<T> selectPage(Class<T> type, Object conditionObject, Page page)`，第三个参数是**原始类型** `Page`；返回的正是传入的那个 `page` 对象（`SelectPageMapper` 调用 `page.setRows(result)` 后返回它）。

### ② Mapper 接口分页

在方法上加 `@PageQuery`，`value` 默认为 `"page"`，必须与 `@Param` 名字一致：

```java
@Mapper
public interface AccountMapper {
    @PageQuery
    @Sql("select id, count(id) from account where id>@arg(id) group by id order by id")
    List<Map> selectPage(@Param("id") Integer id, @Param("page") Page page);
}
```

```java
// 自定义分页参数名
@PageQuery("p")
List<Map> selectPage(@Param("id") Integer id, @Param("p") Page page);
```

### ③ 链式分页

```java
Page<AccountView> page = flexMapper.selectPage(queryDef, AccountView.class, new Page<>(1, 10));
```

### ④ SQL 内联分页

```sql
-- @limit(sql, startRow, pageSize)
select @limit(select @*() from account, 0, 10)

-- @offset(sql, pageSize, startRow)
select @offset(select @*() from account, 10, 0)
```

::: warning 参数顺序
`@limit` 是 `(sql, startRow, pageSize)`，`@offset` 是 `(sql, pageSize, startRow)` —— 后两个参数顺序不同，别写反。
:::

## 实现原理

```text
MethodInfo.setPage(参数名)
   │
   ▼
PageInject 读取 page.startRow / page.pageSize，包裹 @offset 或 @limit 节点
   │
   ▼
PageHandler（ToSQL.toStr 遍历 handler 时）生成 COUNT(*) 语句 + LimitStatement
   │
   ▼
PageAction（InitAction 阶段）执行 COUNT 并写回 page.total
   │
   ▼
各方言 ToSQL 渲染 LimitStatement（PG → LIMIT/OFFSET，Oracle → 旧/新分页语法…）
```

要点：

- `DefaultInjectFactory` 默认注册的是 `new PageInject(true)`，即走 `@offset` 形式；`addInjects()` 会保证 `PageInject` 与 `ScanInject` 始终排在注入链末尾。
- COUNT 语句由框架基于抽象树改写，不需要自己写；`group by`、`union`、手写 SQL 都支持。
- 只有查询结果经过 `ResultSetHandler` 映射，COUNT 的执行发生在 `ActionExecutor` 的 InitAction 阶段。

## 常见坑

| 现象 | 排查 |
| --- | --- |
| 分页结果不对或 SQL 报错 | 检查 `@PageQuery` 的参数名与 `@Param` 是否一致（默认 `page`） |
| 总数一直是 0 | 确认返回的是传入的 `Page` 对象，且没有自己 new 一个 Page 接结果 |
| 手写 SQL 没分页 | 加 `@PageQuery`，或在 SQL 里用 `@limit` / `@offset` |
| SQLServer / Oracle 分页语法异常 | 检查是否选对了 `ToSQLServer08` / `ToOracle11` |

## Page 状态变化

典型状态变化：

```text
new Page<>(2, 20)
  pageNum = 2
  pageSize = 20
  total = 0
  rows = null

PageInject / PageHandler
  读取 page.startRow = (2 - 1) * 20 = 20
  读取 page.pageSize = 20

PageAction
  执行 COUNT 查询
  写回 page.total

主查询
  写回 page.rows
```

最终可以直接读取：

```java
long total = page.getTotal();
Collection<AccountView> rows = page.getRows();
```

## 总数查询何时执行

`PageAction` 判断：

```java
if (total == null || total == 0) {
    executeCount();
}
```

因此：

- 新建 `Page` 的 total 默认为 0，会执行 COUNT；
- 如果复用旧 `Page` 且 total 已经是正数，框架不会重新执行 COUNT；
- 需要重新统计时请创建新的 `Page` 对象，或显式将 total 设为 0。

同一个 `Page` 对象不是线程安全的，不应在多个并发请求间共享。

## 分页查询结果与 COUNT 的关系

COUNT 查询和当前页查询来自同一 SQL 结构：

- 普通 SELECT：把投影替换成 `COUNT(*)`；
- DISTINCT：包装原查询后统计；
- GROUP BY：包装分组查询后统计分组结果数；
- UNION：包装集合运算结果后统计。

因此 `page.total` 表示当前分页语义下的完整结果数量，而不是简单去掉 WHERE。

## Mapper 分页参数

`@PageQuery("p")` 时，方法参数必须同时使用相同的 `@Param("p")`：

```java
@PageQuery("p")
@Sql("select id,name from account where status=@arg(status) order by id")
List<AccountView> selectPage(
        @Param("status") int status,
        @Param("p") Page page
);
```

如果名称不一致，PageAction 找不到参数，总数保持默认值或导致编译/执行失败。

## 空值与默认分页

三个入口对 null `Page` 的行为：

- `TemplateMapper.selectPage(..., null)`：创建默认 `Page` 并通过返回值返回；
- `FlexMapper.selectPage(..., null)`：创建默认 `Page` 并通过返回值返回；
- Mapper `@PageQuery`：需要自行传入非 null 的 `Page` 参数，业务代码通常负责创建。

默认 `Page()` 使用：

```text
pageNum = 1
pageSize = Integer.MAX_VALUE
```

## 相关

- [内置 @函数](/reference/functions)
- [Mapper 接口操作](/usage/mapper)
- [方言与 SQL 翻译](/core/dialect)
