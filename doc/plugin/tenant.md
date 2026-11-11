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

::: warning 旧文档签名已过时
旧资料写 `isTenant(MethodInfo, TableInfo)` 与 `getTenantColumn()`（无参），按当前源码编译不过。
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

源码中**没有 `@IgnoreTenant` 注解**。覆写 `isTenant` 即可精确控制：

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
| `select` | 追加 `tenant_id = ?` |
| `insert` | 自动补齐租户字段 |
| `update` / `delete` | 条件中带上租户值 |

::: tip
因为插件不认识你手写 SQL 的意图，如果 `@Sql` 里已经写了 `tenant_id = ?`，会再追加一次条件 —— 结果正确但冗余。批量插入场景下框架已处理「租户字段重复指定」的问题。
:::

## 相关

- [插件启用方式](/plugin/)
- [数据权限](/plugin/permission)
- [逻辑删除](/plugin/logic-delete)
