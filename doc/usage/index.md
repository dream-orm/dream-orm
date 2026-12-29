---
description: "Mapper、TemplateMapper、IService、FlexMapper 与 JdbcMapper 的完整选择指南、能力对比和组合示例。"
---

# 操作方式总览

dream-orm 提供多个业务入口，但它们不是互相独立的 ORM：

- 共用 `Session`
- 共用数据源和事务
- 共用类型处理器
- 共用监听器、缓存和执行器
- 除 `JdbcMapper` 外，全部进入 SQL AST、插件注入和方言翻译链路

## 1. 如何选择

| 场景 | 推荐入口 |
| --- | --- |
| 手写固定 SQL，保持 MyBatis 风格 | [Mapper 接口操作](/usage/mapper) |
| 单表 CRUD、条件对象、校验、默认值 | [模板操作](/usage/template) |
| 业务层统一列表页/编辑页模型 | [IService 业务层](/usage/service) |
| 复杂单表/多表查询、JOIN、UNION、窗口 | [链式操作 Flex](/usage/flex) |
| 数据库专属语法，不需要翻译 | [JdbcMapper](/usage/jdbc) |

可以按项目团队习惯固定一种，也可以按场景混用。

第一次使用时，建议先跟着[实战教程](/tutorial/)围绕账号管理连续完成 CRUD、条件分页和多租户示例，再回到本页比较各入口的差异。

## 2. 快速对照

### 2.1 Mapper 接口

```java
@Mapper
public interface AccountMapper {
    @Sql("select @*() from account where id=@arg(id)")
    AccountView selectById(@Param("id") Long id);
}
```

特点：

- SQL 显式可见；
- 支持 `@Provider` 动态 SQL；
- 支持 `@*` 列推导、`@foreach`、`@rm_empty`、分页；
- 插件和方言翻译自动生效。

完整教程：[Mapper 接口操作](/usage/mapper)。

### 2.2 TemplateMapper

```java
AccountView account = templateMapper.selectById(AccountView.class, 100L);

List<AccountView> rows =
        templateMapper.selectList(AccountView.class, condition);
```

特点：

- 不需要编写 SQL；
- 自动生成单表 SELECT、INSERT、UPDATE、DELETE、COUNT；
- 支持 `@Conditional`、`@Sort`；
- 支持校验、`@Wrap`、主键策略；
- 不承担复杂 JOIN、UNION、窗口查询。

完整教程：[模板操作](/usage/template)。

### 2.3 IService

```java
public interface AccountService
        extends IService<AccountListView, AccountEditView> {
}

AccountEditView detail = accountService.selectById(100L);
Page<AccountListView> page =
        accountService.selectPage(condition, new Page<>(1, 20));
```

特点：

- 区分列表模型和编辑模型；
- 统一封装 `TemplateMapper` 常用方法；
- 适合业务编排与事务边界；
- Spring/Solon 提供自动注入基类。

完整教程：[IService 业务层](/usage/service)。

### 2.4 FlexMapper

```java
QueryDef query = select(account.id, account.name, count(order.id).as("orderCount"))
        .from(account.leftJoin(order).on(account.id.eq(order.account_id)))
        .where(account.status.eq(1))
        .groupBy(account.id, account.name)
        .orderBy(count(order.id).desc());

Page<AccountSummary> page =
        flexMapper.selectPage(query, AccountSummary.class, new Page<>(1, 20));
```

特点：

- Java 链式构建复杂 SQL AST；
- 支持 JOIN、子查询、UNION、分页、窗口和 JSON 函数；
- APT 生成字段常量，提供编译期检查和 IDE 补全；
- 不依赖手写 SQL 字符串。

完整教程：[链式操作 Flex](/usage/flex)。

### 2.5 JdbcMapper

```java
List<Account> rows = jdbcMapper.queryForList(
        "select * from account where status=?",
        Account.class,
        1
);
```

特点：

- SQL 原样下发；
- 不做解析、插件注入和方言翻译；
- 支持自定义 `StatementSetter` 与 `RowMapping`；
- 仍共享 Session、事务、监听器和缓存执行器。

完整教程：[不翻译的原始 SQL](/usage/jdbc)。

## 3. 能力对比

| 能力 | Mapper | TemplateMapper | IService | FlexMapper | JdbcMapper |
| --- | --- | --- | --- | --- | --- |
| 手写 SQL | 是 | 否 | 否 | 否 | 是 |
| 自动 SQL | 部分 | 是 | 是 | 是 | 表化方法部分 |
| 单表 CRUD | 是 | 是 | 是 | 是 | 是 |
| JOIN / UNION | 是 | 否 | 否 | 是 | 是 |
| 窗口 / JSON 函数 | 是 | 否 | 否 | 是 | 是 |
| 方言翻译 | 是 | 是 | 是 | 是 | 否 |
| 治理插件 | 是 | 是 | 是 | 是 | 否 |
| 模板校验 | 否 | 是 | 是 | 否 | 否 |
| 默认值 Wrapper | 否 | 是 | 是 | 否 | 否 |
| 主键 Sequence | 可手动 | 是 | 是 | 否 | 否 |
| 分页 | 是 | 是 | 是 | 是 | 手动 SQL |
| 动态 SQL | Provider | 条件注解 | 条件注解 | 链式条件 | 自行拼 SQL |

## 4. 共用执行链路

```text
Mapper @Sql ──────┐
TemplateMapper ───┤
FlexMapper ───────┼─> Session → Executor → JDBC
JdbcMapper ───────┘
```

区别在于进入 Session 之前：

```text
Mapper / Template / Flex
    SQL 或表达式 → AST → 插件注入 → 方言翻译

JdbcMapper
    原始 SQL 直接构建 MappedStatement
```

## 5. 混合使用

同一个业务方法可以按每步特点选择不同入口：

```java
@Transactional
public AccountDetailView createAccount(
        AccountEditView view,
        AccountListView snapshot
) {
    // 1. 单表 CRUD：TemplateMapper
    Object id = templateMapper.insertFetchKey(view);

    // 2. 条件统计：FlexMapper
    Long total = flexMapper.selectOne(
            select(count())
                    .from(account)
                    .where(account.status.eq(1)),
            Long.class
    );

    // 3. 审计日志：JdbcMapper 执行数据库专属 INSERT
    jdbcMapper.execute(
            "insert into audit_log(account_id, action, created_at) values(?,?,now())",
            id,
            "CREATE"
    );

    // 4. 固定 SQL：Mapper 接口
    return accountMapper.selectDetail((Long) id);
}
```

这些调用共享同一个 Session，因此属于同一个事务。

## 6. 推荐实践

1. **不要为了统一而统一**：单表复杂查询用 Flex，比强塞进 Template 更清晰。
2. **跨库 SQL 不使用 JdbcMapper**：必须使用 MySQL 风格 AST 入口。
3. **治理能力必须统一入口**：需要租户、权限、逻辑删除自动注入时，使用前四种入口。
4. **热点通用查询优先 Flex/Template**：结构清晰且不依赖数据库专属函数时有更好可维护性。
5. **复杂固定 SQL 使用 Mapper**：可读性通常比超长链式表达式更好。
6. **数据库专属能力使用 JdbcMapper**：接受不跨库的代价。

## 7. 相关

- [快速开始](/guide/quick-start)
- [架构与执行链路](/guide/architecture)
- [SQL 方言翻译](/core/dialect)
- [字段映射规则](/core/mapping)
- [分页](/core/page)
- [事务](/plugin/transaction)
