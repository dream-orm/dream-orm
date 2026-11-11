---
description: "Spring / Solon / 无容器三种事务实现，SessionTemplate 的提交行为与监听器执行时机。"
---

# 事务

事务由 `TransactionFactory` 抽象，不同容器注入不同实现，业务层用法不变。

| 环境 | 工厂 | 事务对象 |
| --- | --- | --- |
| Spring Boot | `com.dream.boot.factory.SpringTransactionFactory` | `com.dream.boot.transaction.SpringTransaction` |
| Solon | `com.dream.solon.factory.SolonTransactionFactory` | `com.dream.solon.transaction.SolonTransaction` |
| 无容器 | `com.dream.drive.factory.DriveTransactionFactory` | `com.dream.drive.transaction.DriveTransaction` |

基础接口是 `com.dream.system.transaction.factory.TransactionFactory` / `Transaction`，另有 `JdbcTransactionFactory` / `JdbcTransaction`。

## Spring Boot

自动装配的 `transactionFactory()` 带 `@ConditionalOnMissingBean`，默认返回 `SpringTransactionFactory`，因此 `@Transactional` 直接生效：

```java
@Service
public class AccountService {
    @Autowired private TemplateMapper templateMapper;

    @Transactional
    public void transfer(Long fromId, Long toId) {
        templateMapper.updateById(...);
        templateMapper.updateById(...);   // 同一事务
    }
}
```

`SessionTemplate` 的 `isAutoCommit()` 固定返回 `false`，`commit()` / `rollback()` / `close()` 都是空实现 —— 真正的连接生命周期由 `SessionHolder`（Spring 环境是 `SpringSessionHolder`）与容器事务管理器托管。框架检测到事务由容器管理时会延迟提交。

## Solon

`SolonTransactionFactory` / `SolonTransaction` 由 solon-plugin 自动装配，配置与 Bean 获取方式见[集成方式](/guide/integration)。

## 无容器

`DefaultDriveFactory` 使用 `DriveTransactionFactory`（`transactionFactory()` 是它唯一额外的 public 方法）。**不要调用 `session.commit()`**：`SessionTemplate` 的 `commit()` / `rollback()` / `close()` 都是空实现，连接由 `SessionHolder` 与事务对象管理。正确的入口是 `TransManager.exec(Supplier<T>)`：

```java
TransManager.exec(() -> {
    templateMapper.updateById(viewA);
    templateMapper.updateById(viewB);   // 同一事务
    return null;
});
```

可以指定传播行为：

```java
TransManager.exec(() -> doSomething(), Propagation.REQUIRES_NEW);
```

支持 `REQUIRED`（默认）、`SUPPORTS`、`MANDATORY`、`REQUIRES_NEW`、`NOT_SUPPORTED`、`NEVER`；`NESTED` 暂不支持，会抛「事务管理器不允许嵌套事务」。相关类还有 `TransactionContext`、`DriveTransaction`。

## 监听器与事务

`ListenerExecutor` 位于 `JdbcExecutor` 外层，所以 `Listener.before()` / `afterReturn()` / `exception()` 都在事务上下文内执行，审计监听器可以安全地使用同一个 `Session` 落库。

非事务场景由框架自动提交；容器托管事务时提交被延后到事务边界。

## 相关

- [集成方式](/guide/integration)
- [Listener 与 SQL 日志](/observe/listener)
- [数据变更审计](/observe/audit)
