---
description: "13 个内置 @函数的实现、参数形式与注意事项，含 @between / @limit / @offset / @scan。"
---

# 内置 @函数

`@函数` 在 SQL 编译阶段展开，由 `DefaultInvokerFactory` 注册，当前内置 **13 个**，包括 `@between`、`@limit`、`@offset` 与内部函数 `@scan`。

本页介绍的是框架 `@函数`。数据库普通函数及其方言映射见 [SQL 函数映射](/reference/sql-functions)。

| 函数 | 实现类（`com.dream.system.antlr.invoker`） | 参数形式 | 说明 |
| --- | --- | --- | --- |
| `@arg` | `ArgInvoker` | `@arg(name)` | 生成预编译占位符 `?`，支持 `对象.属性` |
| `@raw` | `RawInvoker` | 恰好 1 参 | 参数值**直接拼接**进 SQL，null 替换为空串 |
| `@foreach` | `ForEachInvoker` | `@foreach(list)` / `@foreach(list, 模板)` | 遍历集合或数组，逗号连接；双参数形式注入 `item` / `index` |
| `@rm_null` | `RemoveNullInvoker` | `@rm_null(条件)` | 参数为 `null` 时整段去除，空串保留；全空时以 `1=1` 占位 |
| `@rm_empty` | `RemoveEmptyInvoker` | `@rm_empty(条件)` | 参数为 `null` 或空串时整段去除 |
| `@between` | `BetweenInvoker` | 必须 2 参 `@between(col, list)` | 生成 `col BETWEEN ? AND ?`，集合/数组长度必须为 2 |
| `@*` | `StarInvoker` | `@*()` / `@*(table1, table2)` | 按返回类型推导查询列；带参数时只取指定表的列 |
| `@limit` | `LimitInvoker` | **3 参** `@limit(sql, startRow, pageSize)` | 内联分页，`isOffset = false` |
| `@offset` | `OffSetInvoker` | **3 参** `@offset(sql, pageSize, startRow)` | 内联分页，`isOffset = true` |
| `@insert` | `InsertInvoker` | `@insert(obj)` | 按 `@Table` 对象生成 insert 语句 |
| `@insert_map` | `InsertMapInvoker` | 必须 2 参 `@insert_map(table, map)` | 按 Map 生成 insert |
| `@insert_maps` | `InsertMapsInvoker` | 必须 2 参 `@insert_maps(table, list)` | 按 Map 集合批量生成 insert |
| `@scan` | `ScanInvoker` | 内部使用 | 由 `ScanInject` 自动包裹整棵 SQL 树，收集表扫描信息供 `@*` 使用 |

## 常用示例

```sql
-- 参数占位与条件去除
select @*() from account
where @rm_empty(id>@arg(id) and name like concat('%',@arg(name),'%'))

-- 集合展开
delete from account where id in (@foreach(ids))
insert into account(id,name) values @foreach(list,(@arg(item.id),@arg(item.name)))

-- 区间
select @*() from account where @between(age, @arg(ages))

-- 批量插入
insert into account @insert_map(account, map)
```

## 注意事项

::: danger `@raw` 不走预编译
它是字符串拼接，**只**用于表名、排序字段、排序方向这类不可参数化的位置，且绝不要拼接外部输入。
:::

- `@rm_null` 只把 `null` 视为空；`@rm_empty` 还把 `""` 视为空，按需要选择。
- 参数绑定统一写作 `@arg(name)`，`@` 后不能直接跟随 `?`。
- `@*(表名)` 的参数必须是 SQL 中 `from` / `join` 出现过的表，否则抛「函数@*参数值 xxx 未出现在操作表语句」。
- `@limit` 与 `@offset` 的后两个参数顺序**不同**；分页通常由 `PageInject` 自动包裹，手写时才需要它们，见 [分页](/core/page)。
- `@Value` 字段会参与 `@*` 推导（作为常量列），`@Fetch` 字段不会，见 [字段映射规则](/core/mapping)。
- 链式 API 另有一个内部 `@函数` `dream_flex_take_mark`，治理插件内部还有 `dream_mate_*` 系列，均不由业务代码直接使用。

## 扩展函数库

两种扩展入口不要混淆：

- 自定义 SQL 函数节点：通过 `dream.myFunctionFactory` 指定 `MyFunctionFactory` 实现类，或注册同类型 Bean 覆盖 `DefaultMyFunctionFactory`；
- 自定义 `@函数`：通过 `InvokerFactory.addInvoker(function, supplier)` 注册新的 `Invoker`。

SQL 函数与方言映射见 [SQL 函数映射](/reference/sql-functions)，链式函数库见 [链式操作](/usage/flex)。

## 相关

- [Mapper 接口操作](/usage/mapper)
- [分页](/core/page)
- [SQL 函数映射](/reference/sql-functions)
- [方言与 SQL 翻译](/core/dialect)
