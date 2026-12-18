---
description: "@EnableShare 多数据源配置、@Share 路由注解、DataSourceHolder 与 ShardStrategy 分片机制。"
---

# 多数据源与分片

## 启用多数据源

在启动类加 `@EnableShare`，并指定数据源实现类：

```java
import com.dream.boot.share.EnableShare;
import com.zaxxer.hikari.HikariDataSource;

@EnableShare(HikariDataSource.class)
@SpringBootApplication
public class DemoApplication { }
```

`@EnableShare` 有两个同名类，按容器选择：

| 容器 | 全名 | 导入 |
| --- | --- | --- |
| Spring Boot | `com.dream.boot.share.EnableShare` | `@Import(ShareSelector.class)` |
| Solon | `com.dream.solon.share.EnableShare` | `@Import(DataSourceConfiguration.class)` |

两者的属性都是 `Class<? extends DataSource> value()`（**无默认值**）。加了该注解后，由 `DataSourceConfiguration` 读取 `dream.datasource` 并注册 `ShareDataSource`，无需再配置 `spring.datasource`。

```yaml
dream:
  datasource:
    master:
      driverClassName: com.mysql.cj.jdbc.Driver
      jdbcUrl: jdbc:mysql://127.0.0.1:3306/demo
      username: root
      password: 123456
    slave:
      driverClassName: com.mysql.cj.jdbc.Driver
      jdbcUrl: jdbc:mysql://127.0.0.1:3307/demo
      username: root
      password: 123456
```

属性通过反射按字段名设置到数据源实例上，因此键名要与该连接池的 setter 一致（HikariCP 用 `jdbcUrl`，Druid 用 `url`）。

## 指定数据源

```java
@Share("slave")     // 可标在类或方法上
public List<AccountView> selectFromSlave() {
    return templateMapper.selectList(AccountView.class, condition);
}
```

`@Share`（`com.dream.mate.share.annotation.Share`）的 `String value()` **没有默认值**，不写注解时不会默认路由到 `master`。

临时切换：

```java
List<AccountView> list = DataSourceHolder.use("slave", () ->
        templateMapper.selectList(AccountView.class, condition));
```

`DataSourceHolder.use(String, Supplier<T>)` 内部用 `try/finally` 恢复调用前的数据源；嵌套调用结束后会回到外层数据源，没有外层值时则清除。

## 自定义分片策略

分片不是 `Inject` 插件，而是 **Listener + 策略**：

```java
public interface ShardStrategy {
    String strategy(MappedStatement mappedStatement);
}
```

```java
@Bean
public Listener[] listeners() {
    return new Listener[]{new ShardListener(new ShardStrategy() {
        @Override
        public String strategy(MappedStatement mappedStatement) {
            // 按方法、参数或表名返回目标数据源名
            return "slave";
        }
    })};
}
```

- `ShardListener.before()` 在 `strategy(...) != null` 时调用 `DataSourceHolder.set(name)`；
- `afterReturn()` / `exception()` 恢复 `before()` 前的数据源上下文，不会清除外层显式设置；
- 默认实现 `DefaultShardStrategy` 先读 `DataSourceHolder.get()`，再读方法/类上的 `@Share.value()`，都没有则返回 `null`。

需要更底层的控制时，`AbstractDataSource` / `AbstractConnection`（`com.dream.mate.share`）提供了实现读写分离的基类，`AbstractConnection` 只需覆写 `protected Connection getConnection()`。

::: info
源码里**没有** `ShardInject`；分片与多数据源走的是 `ShardListener` + `ShardStrategy` + `DataSourceHolder` 这条链路。
:::

## 相关

- [插件启用方式](/plugin/)
- [Listener 与 SQL 日志](/observe/listener)
- [配置项总表](/reference/config)
