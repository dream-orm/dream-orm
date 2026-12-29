---
description: "多租户与逻辑删除教程：注册 TenantInject、LogicInject，验证查询、写入、更新、删除和 SQL 日志的自动改写。"
---

# 多租户与逻辑删除

前两篇通过 `TemplateMapper` 生成了查询和写入 SQL。本篇在不修改业务条件对象的前提下注册两个插件，让框架在 SQL 编译阶段统一追加：

- 当前租户条件；
- 未删除条件；
- 插入时的租户字段；
- 删除时的逻辑删除改写。

这也是 dream-orm 与简单 SQL 拼接工具最重要的区别：插件改写的是 SQL 抽象树，所以模板 SQL、Mapper `@Sql` 和链式查询会经过同一条治理链路。

## 1. 检查表映射

继续使用三篇教程共用的 `account` 表。它已经包含：

```sql
tenant_id bigint not null default 0,
del_flag  int    not null default 0
```

并继续使用[账号管理 CRUD](/tutorial/account-crud)中的 `Account` 表类：

```java
@Column("tenant_id")
private Long tenantId;

@Column("del_flag")
private Integer delFlag;
```

两个字段必须在表类中存在。插件会通过表元数据判断某张表是否启用租户或逻辑删除；没有映射对应列的普通表不会被默认处理。

## 2. 准备当前租户来源

真实项目通常从登录会话中获取租户。为了让插件与登录框架解耦，定义一个应用侧接口：

```java
public interface TenantContext {
    Long currentTenantId();
}
```

在你的安全模块中实现它，例如从 Spring Security、Sa-Token 或自定义登录上下文中读取当前用户所属租户。不要从请求参数读取租户 ID。

下面注册插件时会把 `TenantContext` 注入 `TenantHandler`，这样 Handler 不需要依赖全局静态变量，也便于编写单元测试。

## 3. 注册治理插件

Spring Boot 项目使用一个配置 Bean 注册插件：

```java
package com.example.account.config;

import com.dream.mate.logic.inject.LogicHandler;
import com.dream.mate.logic.inject.LogicInject;
import com.dream.mate.tenant.inject.TenantHandler;
import com.dream.mate.tenant.inject.TenantInject;
import com.dream.system.inject.Inject;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration
public class GovernanceConfiguration {

    @Bean
    public Inject[] injects(TenantContext tenantContext) {
        TenantHandler tenantHandler = new TenantHandler() {
            @Override
            public Object getTenantObject() {
                return tenantContext.currentTenantId();
            }
        };

        LogicHandler logicHandler = new LogicHandler() {
            @Override
            public String getLogicColumn(String table) {
                return "del_flag";
            }
        };

        return new Inject[]{
                new TenantInject(tenantHandler),
                new LogicInject(logicHandler)
        };
    }
}
```

`TenantHandler` 和 `LogicHandler` 的默认方法已经约束了常见行为：

- 默认租户列名是 `tenant_id`；
- 默认删除列是 `del_flag`；
- 默认正常值是 `0`，删除值是 `1`；
- 表中存在对应列时，默认启用插件。

需要更换列名时，覆写 `getTenantColumn(String table)` 或 `getLogicColumn(String table)`。这两个方法的参数都是**表名字符串**。

## 4. 插件执行顺序

注册多个插件时不需要依赖 Bean 数组顺序。`DefaultInjectFactory` 会按插件的 `order()` 排序：

```text
TenantInject
  → 其它插件
  → LogicInject
  → 关键字转义
  → 自定义插件
  → DynamicInject
  → PageInject
```

因此租户和逻辑条件先附加在逻辑表上，动态表名再替换物理表名，分页最后改写数据 SQL 与 COUNT SQL。完整顺序见[插件启用方式](/plugin/)。

## 5. 验证新增

业务层不需要在新增方法中手工设置租户。继续使用前面的调用：

```java
AccountEditView command = new AccountEditView();
command.setName("Alice");
command.setEmail("alice@example.com");
command.setStatus(1);

Long id = accountService.create(command);
```

假设当前租户 ID 是 `42`，插件会在插入前补齐 `tenant_id`。最终 INSERT 的意图等价于：

```sql
insert into `account`(`name`,`email`,`status`,`tenant_id`)
values (?,?,?,?)
```

参数中包含业务字段和当前租户 `42`。如果 SQL 已经显式写了 `tenant_id`，插件会避免重复补列，但查询和更新条件仍可能追加租户限制。因此业务 SQL 不应主动拼接租户字段。

## 6. 验证查询隔离

继续使用前一篇的条件查询：

```java
AccountQuery query = new AccountQuery();
query.setStatus(1);

Page<AccountListView> page =
        accountService.search(query, 1, 20);
```

插件会在原条件之外追加：

```sql
tenant_id = ?
and del_flag = ?
```

最终 SQL 的意图等价于：

```sql
select ...
from `account`
where `status` = ?
  and `tenant_id` = ?
  and `del_flag` = ?
order by `id` desc
```

分页插件派生 COUNT SQL 时也会保留这两个条件。因此：

- 租户 `42` 只能看到自己的记录；
- `del_flag = 1` 的记录不会出现在列表和总数中；
- 业务查询对象不需要知道租户或删除字段。

如果同一查询包含显式 JOIN，主表条件写入 WHERE，带 ON 的 JOIN 表条件写入各自的 ON。框架不会把右表条件误放到整个查询的 WHERE 中。

## 7. 验证详情、更新与删除

按主键查询同样会被追加租户和逻辑删除条件：

```java
AccountEditView detail = accountService.detail(id);
```

当记录属于其它租户时，SQL 虽然按主键匹配，但租户条件不成立，返回 `null`。这比“先按主键查到记录，再在 Java 中判断租户”更安全，也覆盖了分页、更新和删除。

更新时，插件会把租户和未删除条件加入 WHERE。即使调用方提交了其它租户的主键，也不会更新成功。

执行逻辑删除：

```java
boolean deleted = accountService.delete(id);
```

`deleteById` 的 SQL 会被改写为 UPDATE：

```sql
update `account`
set `del_flag` = ?
where `id` = ?
  and `tenant_id` = ?
  and `del_flag` = ?
```

此后详情查询返回 `null`，列表不再包含该记录，但数据库中原行仍然存在。这正是后续恢复、归档和审计所需要的语义。

## 8. 为什么要按表判断

一个项目通常同时存在业务表、字典表、系统配置表和日志表。插件默认只在表类映射了租户列或删除列时生效，因此不需要为每张表写条件判断。

如果某张表虽然包含 `tenant_id`，业务上却需要全局读取，可以在自定义 `TenantHandler` 中按表名跳过：

```java
@Override
public boolean isTenant(MethodInfo methodInfo, String table) {
    if ("global_dictionary".equals(table)) {
        return false;
    }
    return TenantHandler.super.isTenant(methodInfo, table);
}
```

跳过规则应集中在治理配置中，并写测试覆盖。不要在不同 Service 中零散地用手写 SQL 绕过插件。

## 9. 与事务和审计配合

一次“删除账号并记录审计”通常包含两条语句。用 Spring 事务包住完整业务动作：

```java
@Transactional
public void removeAccount(Long id) {
    boolean deleted = accountService.delete(id);
    if (!deleted) {
        throw new IllegalStateException("账号不存在或已删除");
    }
    auditService.record("ACCOUNT_DELETE", id);
}
```

事务内调用 `TemplateMapper`、Mapper 接口、`FlexMapper` 或 `JdbcMapper` 会共享 Session 和连接。发生运行时异常时，账号删除标记与审计记录一起回滚。

需要注意，`JdbcMapper` 绕过 SQL AST 和治理插件。它适合数据库专属 SQL，但不应作为普通业务表的默认写入口。

## 10. 用一组场景验收插件

至少准备以下测试场景：

1. 租户 A 新增账号，租户 B 查询不到；
2. 租户 A 更新账号后，租户 B 使用相同主键更新返回 `0`；
3. 租户 A 逻辑删除账号后，按主键查询返回 `null`；
4. 分页列表中的 `rows` 与 `total` 都不包含已删除记录；
5. 普通字典表不包含租户列时，插件不会给它追加条件；
6. 显式 JOIN 中，需要治理的关联表在 ON 中追加条件。

测试时开启 `DebugListener`，分别断言最终 SQL 中的条件、占位符和参数顺序。完整测试组织方式见[测试指南](/guide/testing)。

## 11. 常见问题

| 现象 | 优先检查 |
| --- | --- |
| 查询没有追加租户条件 | `Account` 是否映射 `tenant_id`，扫描包是否包含该类 |
| 插入缺少租户列 | `TenantHandler.getTenantObject()` 是否返回非空值 |
| 逻辑删除后仍能查到 | 表类是否映射 `del_flag`，以及 `LogicInject` 是否已注册 |
| 删除后数据库行消失 | 使用了 `JdbcMapper`，或调用了绕过框架的执行入口 |
| JOIN 右表没有条件 | 是否使用了没有 ON 的 NATURAL JOIN 或 JOIN USING，治理场景应改为显式 ON |
| 查询出现两次租户条件 | 业务 SQL 已经手写了租户列，插件又自动追加；删掉手写部分 |
| 分页总数没有按租户过滤 | 查看最终 COUNT SQL，并确认数据与数量查询走同一个 Session 和插件链 |

## 12. 下一步实践

现在可以按照真实业务继续组合：

- 使用[数据权限插件](/plugin/permission)限制部门范围；
- 使用[乐观锁](/plugin/version)处理并发更新；
- 使用[Listener 与 SQL 日志](/observe/listener)记录执行信息；
- 使用[数据变更审计](/observe/audit)记录写入前后数据。

相关参考：

- [插件启用方式](/plugin/)
- [多租户](/plugin/tenant)
- [逻辑删除](/plugin/logic-delete)
- [组合场景](/guide/scenarios)
