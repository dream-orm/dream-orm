---
description: "AbstractAuditListener 的 handle 精确签名、AuditColumn 字段变更信息与拦截钩子。"
---

# 数据变更审计

`AbstractAuditListener` 已完成「取变更前值 → 对比 → 准备变更后值」的脏数据检查，子类只需决定怎么落库。

## 抽象方法

```java
protected abstract void handle(
        Command command,
        TableInfo tableInfo,
        Map<String, Object> primValueMap,
        List<AuditColumn> auditColumnList,
        Session session);
```

| 参数 | 说明 |
| --- | --- |
| `command` | `com.dream.system.config.Command` 枚举：`QUERY` / `UPDATE` / `INSERT` / `DELETE` / `BATCH` / `NONE` |
| `tableInfo` | 本次操作的表信息 |
| `primValueMap` | 主键名 → 主键值 |
| `auditColumnList` | 发生变更的列 |
| `session` | 当前会话，可用来写审计表（与业务同一事务） |

`AuditColumn` 是 `AbstractAuditListener` 的静态内部类，构造器 `(String column, Object oldValue, Object newValue)`，提供：

```java
String getColumn();
Object getOldValue();
Object getNewValue();
```

## 示例

```java
public class DataAuditListener extends AbstractAuditListener {
    @Override
    protected void handle(Command command, TableInfo tableInfo,
                          Map<String, Object> primValueMap,
                          List<AuditColumn> auditColumnList, Session session) {
        for (AuditColumn column : auditColumnList) {
            // column.getColumn() / getOldValue() / getNewValue()
            // 组装审计记录，用 session 或 TemplateMapper 落库
        }
    }
}
```

注册方式与其它监听器相同：

```yaml
dream:
  listeners:
    - com.example.DataAuditListener
```

## 拦截钩子

`AbstractAuditListener` 还提供三个 `protected` 钩子用于缩小审计范围：

| 方法 | 作用 |
| --- | --- |
| `boolean intercept(MappedStatement mappedStatement)` | 按语句（方法）决定是否审计 |
| `boolean intercept(TableInfo tableInfo, ColumnInfo columnInfo)` | 按表/列决定是否记录 |
| `Map<String, Object> query(...)` | 自定义取变更前值的查询 |

只审计特定表可以这样写：

```java
@Override
protected boolean intercept(TableInfo tableInfo, ColumnInfo columnInfo) {
    return "account".equals(tableInfo.getTable());
}
```

::: info
`before` / `afterReturn` 已由父类实现，`exception` 为空实现。审计写库发生在 `ListenerExecutor` 内，与业务操作共用事务边界，见[事务](/plugin/transaction)。
:::

## 相关

- [Listener 与 SQL 日志](/observe/listener)
- [事务](/plugin/transaction)
- [插件启用方式](/plugin/)
