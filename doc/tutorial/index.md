---
description: "dream-orm 实战教程：从账号管理 CRUD、条件分页到多租户与逻辑删除，按步骤完成一套可运行示例。"
---

# 实战教程

这组教程不再逐个介绍 API，而是围绕同一张 `account` 表完成一套连续的开发任务。每一步都给出数据表、Java 代码、调用方式、生成结果和常见错误，适合在跑通快速开始后继续完成一个完整业务闭环。

## 你将完成什么

| 教程 | 完成目标 | 主要入口 |
| --- | --- | --- |
| [账号管理 CRUD](/tutorial/account-crud) | 创建、查询、修改、删除账号，并处理校验和分页结果 | `TemplateMapper` |
| [条件查询与分页](/tutorial/query-and-page) | 组合多个可选条件，生成稳定排序的分页查询 | `TemplateMapper` + 条件注解 |
| [多租户与逻辑删除](/tutorial/tenant-and-logic-delete) | 让查询、写入和删除自动带租户隔离与删除标记 | `Inject` 插件 |

完成后，你会得到以下一组可以直接迁移到业务项目的代码：

```text
com.example.account
├── domain
│   ├── Account.java
│   ├── AccountEditView.java
│   ├── AccountListView.java
│   └── AccountQuery.java
└── service
    └── AccountApplicationService.java
```

## 开始前

请先确认本地具备：

- JDK 8 或更高版本；
- Maven；
- Spring Boot 项目；
- 可连接的 MySQL 或开启 MySQL 模式的 H2 数据库。

如果尚未接入依赖和数据源，先完成[快速开始](/guide/quick-start)。教程使用 `dream-orm-spring-boot-starter`，版本与项目源码保持一致。

## 准备演示表

三篇教程共用下面的表结构。第一篇和第二篇可以直接运行；第三篇会在同一张表上启用租户和逻辑删除插件。

```sql
create table account
(
    id         bigint       not null auto_increment primary key,
    name       varchar(64)  not null,
    email      varchar(128),
    age        int,
    status     int          not null default 1,
    tenant_id  bigint       not null default 0,
    del_flag   int          not null default 0,
    created_at datetime     not null default current_timestamp
);

create index idx_account_tenant_status
    on account (tenant_id, status);
```

字段约定如下：

| 字段 | 含义 |
| --- | --- |
| `status` | `1` 表示启用，`0` 表示停用 |
| `tenant_id` | 数据所属租户；前两篇使用演示默认值 |
| `del_flag` | `0` 表示正常记录，`1` 表示已删除 |
| `created_at` | 创建时间，由数据库提供默认值 |

## 推荐阅读方式

1. 先复制演示表并跑通[账号管理 CRUD](/tutorial/account-crud)。
2. 在现有代码上增加查询对象，阅读[条件查询与分页](/tutorial/query-and-page)。
3. 最后注册治理插件，验证同一套业务代码自动带上租户和删除标记。

每一步都建议开启 `DebugListener`。教程中的 SQL 都是展示最终执行结构，实际列顺序可能因视图字段顺序和插件顺序略有不同，应以监听器输出为准。

## 使用约定

示例重点展示 ORM 层的完整用法，省略了 Controller、登录鉴权和 getter / setter。将这些代码接入项目时，请从现有的登录上下文获取租户和操作人，不要接受客户端传入的租户标识。

## 遇到问题

- 注解和条件的完整属性见[注解手册](/reference/annotations-index)。
- SQL 没有按预期翻译时，先看[方言与 SQL 翻译](/core/dialect)。
- 插件没有生效时，检查表类是否映射了对应字段，再检查插件是否已注册。
- 需要排查最终 SQL、参数和执行耗时时，查看[Listener 与 SQL 日志](/observe/listener)。
