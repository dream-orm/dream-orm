---
description: "四种操作方式总览：Mapper 接口、模板、IService、链式、原始 SQL。"
---

# 四种操作方式

同一个内核，四种入口。可以按团队习惯固定一种，也可以按场景混用。

| 方式 | 入口 | 最适合 |
| --- | --- | --- |
| [Mapper 接口操作](/usage/mapper) | `@Mapper` + `@Sql` | 复杂 SQL、贴近 MyBatis 的写法 |
| [模板操作](/usage/template) | `TemplateMapper` | 单表 CRUD，条件对象 + 注解推导 |
| [IService 业务层](/usage/service) | `IService<ListView, EditView>` | 业务层复用，列表页/编辑页分离 |
| [链式操作 Flex](/usage/flex) | `FlexMapper` + `QueryDef` | 复杂查询、多表 join、类型安全 |
| [不翻译的原始 SQL](/usage/jdbc) | `JdbcMapper` | 数据库特有语法 |

## 快速对照

```java
// ① 写 SQL
@Sql("select @*() from account where id=@?(id)")
AccountView selectById(@Param("id") Integer id);

// ② 不写 SQL
templateMapper.selectById(AccountView.class, 1);

// ③ 链式（需 @EnableFlexAPT）
QueryDef q = select(account.id, account.name).from(account).where(account.id.eq(1));
flexMapper.selectOne(q, AccountView.class);

// ④ 原样下发（需引入 dream-orm-jdbc 并注册 JdbcMapper）
jdbcMapper.queryForList("select * from account where age > ?", AccountView.class, 18);
```

::: tip
除了第 ④ 种，其余三种都走完整的编译 → 注入 → 翻译链路，治理插件与方言翻译对它们一视同仁。
:::
