---
description: "PermissionInject 与 PermissionHandler 的三参数 getPermission 签名及使用示例。"
---

# 数据权限

`PermissionInject` 把你返回的条件 SQL 注入到查询/更新/删除的 where 条件里，常用于按部门、按组织范围过滤数据。

## Handler 接口

`com.dream.mate.permission.inject.PermissionHandler` **没有任何 default 方法**：

```java
public interface PermissionHandler {
    boolean isPermissionInject(MethodInfo methodInfo, String table);
    String getPermission(String table, String alias, ToSQL toSQL);
}
```

::: danger 第三个参数不能省
`getPermission` 是 **3 个参数**：`(String table, String alias, ToSQL toSQL)`。旧文档/示例注释里的两参数版本 `getPermission(String table, String alias)` 与源码不符。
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
返回的是**条件 SQL 字符串**，会被并入抽象树解析，请按 MySQL 语法书写；不要拼接未经校验的外部输入。
:::

## 相关

- [插件启用方式](/plugin/)
- [多租户](/plugin/tenant)
- [逻辑删除](/plugin/logic-delete)
