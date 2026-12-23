---
description: "@Conditional、@Sort 与 Order 枚举，15 个内置条件类生成的 SQL 及适用参数类型。"
---

# 条件与排序

模板操作通过条件对象上的注解生成 where 条件与 order by，无需手写 SQL。

## 注解

`com.dream.template.annotation.Conditional`：

| 属性 | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `value` | `Class<? extends Condition>` | 必填 | 条件类型 |
| `column` | `String` | `""` | 显式指定列名，为空时用属性名 |
| `nullFlag` | `boolean` | `true` | 参数为空时该条件不参与拼接 |
| `or` | `boolean` | `false` | 是否用 `or` 连接成括号组 |

`com.dream.template.annotation.Sort`：

| 属性 | 类型 | 默认 | 说明 |
| --- | --- | --- | --- |
| `value` | `Order` | `Order.ASC` | 排序方向 |
| `column` | `String` | `""` | 显式指定排序列 |

`Order` 枚举包含 `ASC("asc")` 与 `DESC("desc")`，通过 `getOrderType()` 获取排序关键字；`@Sort` 使用 `column` 指定列、`value` 指定排序方向。

`@Sort.column` 能匹配表字段时，框架输出带表名和方言转义的排序字段；匹配不到时按原始排序表达式输出。不要在 `column` 中拼接外部输入。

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

::: info
`nullFlag = true` 的条件整体被 `@rm_empty(...)` 包裹，字段值为 `null` 或空字符串时该条件消去；空白字符串和空集合不会被视为空。
:::

## 条件组合

### AND 条件

`or = false` 的条件按 `AND` 连接：

```java
public class AccountCondition {
    @Conditional(EqCondition.class)
    private Integer status;

    @Conditional(GeqCondition.class)
    private Integer age;
}
```

字段都有值时生成：

```sql
WHERE `status`=? AND `age`>=?
```

### OR 分组

`or = true` 的条件先组成一个 OR 括号组：

```java
public class AccountCondition {
    @Conditional(EqCondition.class)
    private Integer status;

    @Conditional(ContainsCondition.class, or = true)
    private String name;

    @Conditional(EqCondition.class, or = true)
    private String code;
}
```

状态、名称、编码均有值时生成：

```sql
WHERE (`name` LIKE ... OR `code`=?) AND `status`=?
```

OR 条件全部为空时只保留 AND 条件；过滤后整个条件对象为空时不生成 WHERE。

### 列名解析

`@Conditional(column = "...")`：

- 按表元数据查找；
- 可写 Java 属性名或数据库列名；
- 最终 SQL 使用 `ColumnInfo.column` 对应的真实数据库列，并由方言转义；
- 找不到列时抛 `DreamRunTimeException`。

### 空集合与 null

`@rm_empty` 只判断 `null` 和空字符串，不判断集合是否为空：

```java
condition.setIds(Collections.emptyList());
// 仍会生成 col in ()
```

调用前应保证集合非空：

```java
if (ids != null && !ids.isEmpty()) {
    condition.setIds(ids);
}
```

`nullFlag = false` 时不做空值过滤。`EqCondition` 收到 null 仍生成 `col=?`，SQL 中 `NULL=NULL` 不成立；查询 NULL 时应使用 `NullCondition`，并将其放在允许 null 的条件对象中。

## 15 个内置条件类

均位于 `com.dream.template.condition`：

| 条件类 | 生成的 SQL 片段 | 适用参数 |
| --- | --- | --- |
| `EqCondition` | `col = ?` | 任意 |
| `NeqCondition` | `col <> ?` | 任意 |
| `GtCondition` | `col > ?` | 任意 |
| `GeqCondition` | `col >= ?` | 任意 |
| `LtCondition` | `col < ?` | 任意 |
| `LeqCondition` | `col <= ?` | 任意 |
| `InCondition` | `col in (?,?,…)` | 集合或数组 |
| `NotInCondition` | `col not in (?,?,…)` | 集合或数组 |
| `InStrCondition` | `FIND_IN_SET(?, col) > 0` | 字符串（逗号串包含判断） |
| `BetweenCondition` | `col BETWEEN ? AND ?` | 长度必须为 2 的集合或数组 |
| `ContainsCondition` | `col like concat('%', ?, '%')` | 字符串（全模糊） |
| `StartWithCondition` | `col like concat(?, '%')` | 字符串（前缀） |
| `EndWithCondition` | `col like concat('%', ?)` | 字符串（后缀） |
| `NullCondition` | `col is null` | 无需参数 |
| `NotNullCondition` | `col is not null` | 无需参数 |

::: warning
- `BetweenCondition` 要求字段类型是 `Collection` 或数组，否则抛「between字段类型必须是集合或数组」；集合长度必须为 2。
- `StartWithCondition` 生成 `'值%'`，`EndWithCondition` 生成 `'%值'`。
- `InStrCondition` 适合判断字段值是否包含在逗号分隔字符串中。
:::

## 自定义条件

`Condition` 接口只有一个方法（注意签名是 2 个参数）：

```java
public interface Condition {
    String getCondition(String column, Field field);
}
```

```java
import com.dream.antlr.util.AntlrUtil;
import com.dream.system.antlr.invoker.ArgInvoker;
import com.dream.system.util.SystemUtil;

public class MyCondition implements Condition {
    @Override
    public String getCondition(String column, Field field) {
        // SystemUtil.key(column) 生成带反引号的列名
        return SystemUtil.key(column) + " like "
                + AntlrUtil.invokerSQL(ArgInvoker.FUNCTION, field.getName());
    }
}
```

返回值是带 `@函数` 的 SQL 片段，由编译链统一解析。

## 相关

- [模板操作](/usage/template)
- [数据填充与校验](/reference/validation)
- [内置 @函数](/reference/functions)
