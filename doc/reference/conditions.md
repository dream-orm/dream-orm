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

`Order` 枚举只有 `ASC("asc")` / `DESC("desc")`，提供 `getOrderType()`；**没有** `order` 序号属性（旧文档里的 `@Sort(order = 1)` 不存在）。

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
`nullFlag = true` 的条件整体被 `@non(...)` 包裹以剔除空值；`or = true` 的条件用 `or` 连接成括号组。
:::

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
- `StartWithCondition` 是 `'值%'`，`EndWithCondition` 是 `'%值'` —— 旧文档把两者写反了。
- `InStrCondition` 与 `@Value` 是 v1.4.2 新增；`tree` 相关能力已删除。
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
import com.dream.system.antlr.invoker.MarkInvoker;
import com.dream.system.util.SystemUtil;

public class MyCondition implements Condition {
    @Override
    public String getCondition(String column, Field field) {
        // SystemUtil.key(column) 生成带反引号的列名
        return SystemUtil.key(column) + " like "
                + AntlrUtil.invokerSQL(MarkInvoker.FUNCTION, field.getName());
    }
}
```

返回值是带 `@函数` 的 SQL 片段，由编译链统一解析。旧文档中的三参数签名 `getCondition(String table, String column, String field)` 与源码不符。

## 相关

- [模板操作](/usage/template)
- [数据填充与校验](/reference/validation)
- [内置 @函数](/reference/functions)
