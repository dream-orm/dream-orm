---
description: "TenantInject 与 TenantHandler 的真实方法签名、默认租户列判断与跳过方式。"
---

# 多租户

`TenantInject` 在查询时追加租户条件、插入时补租户字段、更新/删除时带租户条件，全部作用于抽象树。

## Handler 接口

`com.dream.mate.tenant.inject.TenantHandler` 的真实定义：

```java
public interface TenantHandler {
    default boolean isTenant(MethodInfo methodInfo, String table) {
        if (methodInfo != null) {
            TableInfo tableInfo = methodInfo.getConfiguration()
                    .getTableFactory().getTableInfo(table);
            return tableInfo != null
                    && tableInfo.getColumnInfo(getTenantColumn(table)) != null;
        }
        return false;
    }

    default String getTenantColumn(String table) {
        return "tenant_id";
    }

    Object getTenantObject();   // 返回 Object
}
```

| 方法 | 默认 | 说明 |
| --- | --- | --- |
| `isTenant(MethodInfo, String table)` | 表中存在租户列时为 `true` | 第二参数是**表名字符串**，不是 `TableInfo` |
| `getTenantColumn(String table)` | `"tenant_id"` | **带 `String table` 参数** |
| `getTenantObject()` | 必须实现 | 当前租户值 |

::: warning 方法签名
`isTenant` 的第二个参数是 `String table`，`getTenantColumn` 必须接收 `String table`。
:::

## 启用

```java
@Bean
public Inject[] injects() {
    return new Inject[]{new TenantInject(new TenantHandler() {
        @Override
        public Object getTenantObject() {
            return LoginHelper.getTenantId();   // 当前登录租户
        }
    })};
}
```

自定义租户列名：

```java
new TenantInject(new TenantHandler() {
    @Override
    public String getTenantColumn(String table) {
        return "org_id";
    }

    @Override
    public Object getTenantObject() {
        return LoginHelper.getOrgId();
    }
});
```

## 跳过某张表或某个方法

通过覆写 `TenantHandler.isTenant(...)`，可以按表名或 `MethodInfo` 精确控制是否启用租户：

```java
new TenantInject(new TenantHandler() {
    @Override
    public boolean isTenant(MethodInfo methodInfo, String table) {
        // 系统表不注入租户条件；也可以按 methodInfo 判断是否跳过
        if ("sys_config".equals(table)) return false;
        return TenantHandler.super.isTenant(methodInfo, table);
    }

    @Override
    public Object getTenantObject() {
        return LoginHelper.getTenantId();
    }
});
```

## 生效后的行为

| 操作 | 改写 |
| --- | --- |
| `select` | 主表条件写入 `WHERE`，显式 JOIN 写入 `ON`，逗号连接和无 `ON` 的 `CROSS JOIN` 写入 `WHERE` |
| `insert ... values` / `insert ... set` | 自动补齐租户列和租户值，并同步行别名列 |
| `insert ... select` | 向目标列和每个 SELECT/集合运算分支追加租户值 |
| `update` / `delete` | 主表条件写入 `WHERE`，显式 JOIN 写入 `ON`，逗号连接写入 `WHERE` |

::: tip
因为插件不认识你手写查询条件的意图，如果查询或更新条件里已经写了 `tenant_id = ?`，仍会追加一次租户限制。插入场景会检测已有租户列，避免重复补列。

租户 `INSERT ... SELECT` 必须具备显式列清单，且 SELECT 不能包含 `*` 或 `table.*` 通配符；否则无法安全保持目标列与查询结果列数量一致，框架会直接抛出 `AntlrException`，不会静默生成缺少租户值的 SQL。
:::

## 相关

- [插件启用方式](/plugin/)
- [数据权限](/plugin/permission)
- [逻辑删除](/plugin/logic-delete)
