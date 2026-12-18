---
description: "PermissionInject 与 PermissionHandler 的三参数 getPermission 签名及使用示例。"
---

# 数据权限

`PermissionInject` 把你返回的条件 SQL 注入到查询、更新和删除语句中，常用于按部门、按组织范围过滤数据。

## Handler 接口

`com.dream.mate.permission.inject.PermissionHandler` **没有任何 default 方法**：

```java
public interface PermissionHandler {
    boolean isPermissionInject(MethodInfo methodInfo, String table);
    String getPermission(String table, String alias, ToSQL toSQL);
}
```

::: warning 方法签名
`getPermission` 必须实现为 `(String table, String alias, ToSQL toSQL)`。
:::

## 启用

```java
@Bean
public Inject[] injects() {
    return new Inject[]{new PermissionInject(new PermissionHandler() {
        @Override
        public boolean isPermissionInject(MethodInfo methodInfo, String table) {
            // 可按方法或表判断是否启用
            return !"sys_dict".equals(table);
        }

        @Override
        public String getPermission(String table, String alias, ToSQL toSQL) {
            return alias + ".dept_id in (1,2,3)";
        }
    })};
}
```

`alias` 是当前语句里该表的别名（无别名时为表名），拼接条件时务必带上它，多表 join 才不会歧义。`ToSQL` 参数可用于按目标方言生成不同条件表达式。

主表权限写入 `WHERE`；显式 `JOIN` 的权限写入 `ON`，以保留外连接语义；逗号连接和无 `ON` 的 `CROSS JOIN` 写入 `WHERE`。权限条件会作为整体加括号，因此返回值中包含 `OR` 也不会改变外层条件优先级。

## 动态权限范围

通常权限范围来自登录上下文，把它放进 Handler 实现里即可：

```java
public class DeptPermissionHandler implements PermissionHandler {
    @Override
    public boolean isPermissionInject(MethodInfo methodInfo, String table) {
        return LoginHelper.isDataScopeLimited();
    }

    @Override
    public String getPermission(String table, String alias, ToSQL toSQL) {
        List<Long> deptIds = LoginHelper.getDeptIds();
        String joined = deptIds.stream().map(String::valueOf).collect(Collectors.joining(","));
        return alias + ".dept_id in (" + joined + ")";
    }
}
```

::: warning
返回的是**条件 SQL 片段**，会原样输出并由框架整体加括号，请按目标方言语法书写；不要拼接未经校验的外部输入。
:::

## 相关

- [插件启用方式](/plugin/)
- [多租户](/plugin/tenant)
- [逻辑删除](/plugin/logic-delete)
