---
description: "多租户、逻辑删除、分页、乐观锁、事务、动态表名和跨方言迁移的组合场景。"
---

# 组合场景

单个插件或 API 的用法可以查看对应专题页。本页把生产项目中最常见的组合方式放在一起，说明它们在同一条 SQL 执行链路上如何协作。

## 多租户 + 逻辑删除 + 分页

三个能力都作用于 SQL 抽象树，可以同时注册：

```java
@Configuration
public class GovernanceConfig {

    @Bean
    public Inject[] injects() {
        return new Inject[]{
                new TenantInject(new TenantHandler() {
                    @Override
                    public Object getTenantObject() {
                        return LoginHelper.getTenantId();
                    }
                }),
                new LogicInject(new LogicHandler() {
                    @Override
                    public String getLogicColumn(String table) {
                        return "del_flag";
                    }
                })
        };
    }
}
```

业务查询只需要使用普通的模板条件或 Mapper SQL：

```java
public Page<AccountView> search(int pageNum, int pageSize) {
    AccountQuery condition = new AccountQuery();
    condition.setName("Ali");
    return templateMapper.selectPage(
            AccountView.class,
            condition,
            new Page<>(pageNum, pageSize)
    );
}
```

最终执行顺序是：

```text
模板生成 SQL
  → 多租户追加 tenant_id 条件
  → 逻辑删除追加 del_flag = 0 条件
  → 分页改写数据 SQL 和 COUNT SQL
  → 方言翻译
  → JDBC 执行
```

注意：

- 数据 SQL 和 COUNT SQL 都会带上租户与逻辑删除条件。
- JOIN 中满足 `isTenant` / `isLogic` 的表都会分别追加条件。
- 如果 SQL 已经手写了租户列，插件仍可能追加重复条件；结果通常正确，但会产生冗余。
- 业务表没有注册 `tenant_id` 或 `del_flag` 列时，对应 Handler 的默认判断会返回 `false`。

参见 [多租户](/plugin/tenant)、[逻辑删除](/plugin/logic-delete) 和 [分页](/core/page)。

## 乐观锁 + 事务

模板更新可以配合乐观锁检测并发修改：

```java
@Service
public class AccountService {

    private final TemplateMapper templateMapper;

    public AccountService(TemplateMapper templateMapper) {
        this.templateMapper = templateMapper;
    }

    @Transactional
    public void rename(Long id, String newName) {
        AccountView view = templateMapper.selectById(AccountView.class, id);
        view.setName(newName);

        int rows = templateMapper.updateById(view);
        if (rows == 0) {
            throw new OptimisticLockConflictException("账号已被其他请求修改");
        }
    }
}
```

插件会在 UPDATE 中生成类似条件：

```sql
UPDATE `account`
SET `name`=?, `version`=?
WHERE `id`=? AND `version`=?
```

版本不一致时更新 0 行。业务可以选择重试、提示冲突或抛出异常。抛出运行时异常可让 Spring 事务回滚。

参见 [乐观锁](/plugin/version) 和 [事务](/plugin/transaction)。

## Mapper、Template、Flex 共用事务

在 Spring Boot 中，Mapper、`TemplateMapper`、`FlexMapper` 和 `JdbcMapper` 都从同一个 `Session` / 数据源获取连接。容器事务内可以混合使用：

下面的示例省略了业务 Mapper 方法 `markImported` 和 `buildAuditInsert` 的声明，重点展示事务内共享 Session 的使用方式：

```java
@Service
public class AccountApplicationService {

    private final AccountMapper accountMapper;
    private final TemplateMapper templateMapper;
    private final FlexMapper flexMapper;

    public AccountApplicationService(
            AccountMapper accountMapper,
            TemplateMapper templateMapper,
            FlexMapper flexMapper
    ) {
        this.accountMapper = accountMapper;
        this.templateMapper = templateMapper;
        this.flexMapper = flexMapper;
    }

    @Transactional
    public void importAccount(AccountView view) {
        templateMapper.insert(view);
        accountMapper.markImported(view.getId());
        flexMapper.execute(buildAuditInsert(view));
    }
}
```

三条语句处于同一个 Spring 事务中，任意一步抛出异常都会回滚。不要在方法内部再次手动提交连接。

无容器模式使用 `TransManager.exec(...)`，不要在 `SessionTemplate` 上调用空的 `commit()` / `rollback()` 方法。参见 [事务](/plugin/transaction)。

## 动态表名 + 二级缓存

动态表名会在编译阶段把逻辑表名替换为运行期表名：

```java
new DynamicInject(new DynamicHandler() {
    @Override
    public boolean isDynamic(MethodInfo methodInfo, String table) {
        return "account_log".equals(table);
    }

    @Override
    public String process(String table) {
        return table + "_" + YearMonth.now().format(
                DateTimeFormatter.ofPattern("yyyyMM")
        );
    }
});
```

与二级缓存一起使用时要注意：

- 缓存失效以语句涉及的表集合为依据。
- 动态表名随时间变化后，同一业务方法可能对应不同物理表。
- 跨月、扩容或历史表查询场景应按实际路由结果评估缓存 key。

没有外部写入并且查询路由稳定的单系统，可以放心使用 `MemoryCache`；存在直接改库或跨系统写入时，二级缓存无法感知外部变更。

参见 [动态表名](/plugin/dynamic) 和 [缓存](/plugin/cache)。

## MySQL 写法运行在 PostgreSQL

应用代码继续使用 MySQL 风格 SQL：

```sql
SELECT
  GROUP_CONCAT(`name` ORDER BY `id`),
  IFNULL(`remark`, '')
FROM `account`
WHERE `age`>=@arg(age)
ORDER BY `id`
LIMIT 0,20
```

把 `dream.toSQL` 配置为 `com.dream.antlr.sql.ToPostgreSQL` 后，会在执行前转换为 PostgreSQL 等价语法：

```sql
SELECT
  STRING_AGG(CAST("name" AS TEXT), ',' ORDER BY "id"),
  COALESCE("remark", '')
FROM "account"
WHERE "age">=?
ORDER BY "id"
LIMIT 20 OFFSET 0
```

迁移时遵循两个规则：

1. 源码统一写 MySQL 风格，不写 `STRING_AGG`、`::varchar` 等目标库语法。
2. 先查看 [方言兼容矩阵](/reference/dialect-matrix)；标为“拒绝”的语法不会静默降级，必须改用便携写法或通过 `JdbcMapper` 下发目标库专属 SQL。

## 查询排查顺序

组合场景出问题时，按固定顺序检查：

1. 开启 [DebugListener](/observe/listener)，确认最终 SQL 和参数。
2. 检查插件是否错误命中了某些表或字段。
3. 用 `Database` 和 [方言兼容矩阵](/reference/dialect-matrix) 判断目标库是否支持该语法。
4. 如果 SQL 在解析阶段就失败，用 `SqlParserFeatureTest` 的写法做最小复现。
5. 如果参数值错位，检查 `@arg()`、`@foreach()`、`@*()` 与查询子句的顺序。

## 相关

- [MySQL 语法与支持范围](/reference/sql-compatibility)
- [方言兼容矩阵](/reference/dialect-matrix)
- [插件与治理](/plugin/)
- [测试指南](/guide/testing)
