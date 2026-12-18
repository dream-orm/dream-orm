---
description: "LogicInject 的真实 Handler 签名、delete 改 update 的实现与自定义删除字段。"
---

# 逻辑删除

开启后：查询和更新自动追加未删除条件，`delete` 语句被改写成单表 `update`（把删除标识置为删除值）。

## Handler 接口

`com.dream.mate.logic.inject.LogicHandler`：

```java
public interface LogicHandler {
    default boolean isLogic(MethodInfo methodInfo, String table) {
        if (methodInfo != null) {
            TableInfo tableInfo = methodInfo.getConfiguration()
                    .getTableFactory().getTableInfo(table);
            return tableInfo != null
                    && tableInfo.getColumnInfo(getLogicColumn(table)) != null;
        }
        return false;
    }

    default String getNormalValue()  { return "0"; }
    default String getDeletedValue() { return "1"; }
    default List<LogicField> logicFields(MethodInfo methodInfo, String table) { return null; }

    String getLogicColumn(String table);   // 抽象方法，必须实现
}
```

| 方法 | 默认 | 说明 |
| --- | --- | --- |
| `isLogic(MethodInfo, String table)` | 表中存在逻辑列时为 `true` | 第二参数是表名字符串 |
| `getNormalValue()` | `"0"` | 未删除值 |
| `getDeletedValue()` | `"1"` | 已删除值 |
| `logicFields(MethodInfo, String table)` | `null` | 删除时顺带更新的字段 |
| `getLogicColumn(String table)` | **必须实现** | 逻辑列名，带 `String table` 参数 |

## 启用

```java
@Bean
public Inject[] injects() {
    return new Inject[]{new LogicInject(new LogicHandler() {
        @Override
        public String getLogicColumn(String table) {
            return "del_flag";
        }
    })};
}
```

只覆写 `getLogicColumn` 即可：默认值 0/1 与「表里有该列就生效」的判断都由接口 default 提供。

删除时顺带更新其它字段（如删除时间）：

```java
new LogicInject(new LogicHandler() {
    @Override
    public String getLogicColumn(String table) {
        return "del_flag";
    }

    @Override
    public List<LogicField> logicFields(MethodInfo methodInfo, String table) {
        return Arrays.asList(new LogicField("delete_time", "now()"));
    }
});
```

`LogicField` 的构造器是 `LogicField(String column, String value)`，提供 `getColumn()` / `getValue()`。项目编译目标为 JDK 8，这里用 `Arrays.asList(...)` 而非 `List.of(...)`。

## 改写原理

`LogicInject.inject()` 注册 `LogicInvoker` 并包裹语句；真正的改写发生在 `LogicDeleteHandler`：

```java
UpdateStatement updateStatement = new UpdateStatement();
updateStatement.setConditionList(columnStatements);   // del_flag = 删除值 + logicFields
updateStatement.setTable(tableSymbolStatement);
updateStatement.setWhere(deleteStatement.getWhere());
deleteStatement.setActualStatement(updateStatement);
```

也就是说，抽象树上的 `DeleteStatement` 被替换成了等价的 `UpdateStatement`，方言翻译器只看到更新语句。

查询和更新会同时过滤主表与直接 JOIN 的逻辑删除表：主表条件写入 `WHERE`，显式 JOIN 写入 `ON`，逗号连接和无 `ON` 的 `CROSS JOIN` 写入 `WHERE`。多表 DELETE 无法等价改写为一条单表 UPDATE，因此会明确拒绝。

## 注意

- 逻辑删除对 `@Sql` 手写的 `delete` 一样生效；
- 若表类里没有 `@Column` 注册的逻辑列，`isLogic` 默认返回 `false`，插件不会生效；
- 插件只作用于经过框架的 SQL，外部系统直接执行 `delete` 不会被改写。

## 相关

- [插件启用方式](/plugin/)
- [多租户](/plugin/tenant)
- [字段映射规则](/core/mapping)
