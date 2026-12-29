---
description: "Spring Boot、Solon 与无容器三种接入方式，含自动装配条件、覆盖规则与手写装配示例。"
---

# 集成方式

三种容器的差异只在「谁来装配组件」，业务代码与 SQL 写法完全一致。

## Spring Boot

引入 `dream-orm-spring-boot-starter` 即可。自动装配入口同时写在两处，兼容 Spring Boot 2.7、3.x 与 4.x：

```text
META-INF/spring.factories
META-INF/spring/org.springframework.boot.autoconfigure.AutoConfiguration.imports
```

两个自动装配类均要求 `@ConditionalOnSingleCandidate(DataSource.class)`，因此先按 Spring Boot 标准方式配置数据源。

### 覆盖默认组件

所有自动装配的 `@Bean` 都带 `@ConditionalOnMissingBean`，注册同类型 Bean 即可替换：

```java
@Bean
public ToSQL toSQL() {
    return new ToPostgreSQL();
}

@Bean
public Inject[] injects() {
    return new Inject[]{new TenantInject(new MyTenantHandler())};
}

@Bean
public Listener[] listeners() {
    return new Listener[]{new DebugListener()};
}
```

### 手动指定扫描包

除了 YAML 的 `dream.tablePackages` / `dream.mapperPackages`，也可以注册 `com.dream.boot.bean.ConfigurationBean`：

```java
@Bean
public static ConfigurationBean configurationBean() {
    List<String> packages = Arrays.asList("com.example.demo");
    return new ConfigurationBean(packages, packages); // 表包、Mapper 包
}
```

### 推荐的应用配置：`DreamConfig`

实际项目建议由应用侧提供一个 `DreamConfig`，显式声明主数据源、主键策略、扫描包、插件数组和 `JdbcMapper`，starter 只负责补齐其余默认组件：

```java
@Configuration
public class DreamConfig {

    @Primary
    @Bean(name = "dataSource")
    @ConfigurationProperties(prefix = "spring.datasource.master")
    public HikariDataSource dataSource() {
        return new HikariDataSource();
    }

    @Bean
    public Sequence sequence() {
        return new SnowFlakeSequence();
    }

    @Bean
    public static ConfigurationBean configurationBean() {
        List<String> packages = Arrays.asList("com.example.demo");
        return new ConfigurationBean(packages, packages);
    }

    @Bean
    public Inject[] injects() {
        return new Inject[]{
                new TenantInject(new MyTenantHandler()),
                new LogicInject(new MyLogicHandler())
        };
    }

    @Bean
    public Listener[] listeners() {
        return new Listener[]{new DebugListener()};
    }

    @Bean
    public JdbcMapper jdbcMapper(Session session) {
        return new DefaultJdbcMapper(session);
    }
}
```

`ConfigurationBean` 实现了 `BeanDefinitionRegistryPostProcessor`，它的 `@Bean` 方法应声明为 `static`，避免配置 Bean 被过早创建；这一点在 Spring Boot 3 / 4 中尤其重要。

::: warning 两个同名类
`com.dream.boot.bean.ConfigurationBean`（Spring）实现了 `BeanDefinitionRegistryPostProcessor`、`FactoryBean<Configuration>`、`EnvironmentAware`，负责把 `@Mapper` 接口注册成 Bean；`com.dream.solon.bean.ConfigurationBean`（Solon）只是一个持有配置的普通类。两者**不能混用**。
:::

启动链路已由 `dream-orm-tests` 中的 `SpringBootStarterSmokeTest` 覆盖：默认使用 Spring Boot 2.7，`-Pspring-boot-3` 使用 JDK 17 和 Spring Boot 3.2，`-Pspring-boot-4` 使用 JDK 17 和 Spring Boot 4.2，执行同一套 `DreamConfig + H2 + Mapper + Spring 事务` 场景。

测试结构与命令见 [测试指南](/guide/testing)，组合使用多租户、逻辑删除、事务和缓存见 [组合场景](/guide/scenarios)。

### Mapper 接口

`mapperPackages` 扫描到的 `@Mapper` 接口会被注册为 Bean，可直接注入：

```java
@Autowired
private AccountMapper accountMapper;
```

## Solon

引入 `dream-orm-solon-plugin`，插件入口 `com.dream.solon.plugin.DreamPlugin` 由 `META-INF/solon/dream-solon-plugin.properties` 声明。其配置类条件是 `@Condition(onClass = DataSource.class)`（**不是** Spring 的 `@ConditionalOnSingleCandidate`），每个 `@Bean` 使用 `@Condition(onMissingBean = ...)`。

先注册数据源 Bean，其余写在 `app.yml`：

```java
@Configuration
public class Config {
    @Bean(name = "db1", typed = true)
    public DataSource db1(@Inject("${test.db1}") HikariDataSource ds) {
        return ds;
    }

    @Bean
    public ToSQL toSQL() {
        return new ToMySQL();
    }
}
```

```yaml
dream:
  cache: com.dream.system.cache.MemoryCache
  listeners:
    - com.dream.drive.listener.DebugListener
  tablePackages:
    - com.example.demo
  mapperPackages:
    - com.example.demo
```

从容器中取业务入口：

```java
TemplateMapper templateMapper = Solon.context().getBean(TemplateMapper.class);
FlexMapper flexMapper = Solon.context().getBean(FlexMapper.class);
```

业务层继承 `com.dream.solon.impl.ServiceImpl<ListView, EditView>`，容器会注入 `TemplateMapper`。

## 不使用任何容器

用 `com.dream.drive.factory.DefaultDriveFactory` 直接装配（位于 `dream-orm-drive`）：

```java
DataSource dataSource = ...;
DefaultDriveFactory factory = new DefaultDriveFactory(
        dataSource,
        Arrays.asList("com.example.demo"),  // tablePackages
        Arrays.asList("com.example.demo")); // mapperPackages

TemplateMapper templateMapper = factory.templateMapper();
FlexMapper flexMapper = factory.flexMapper();
Session session = factory.session();
ToSQL toSQL = factory.toSQL();
```

`DriveFactory` 接口只声明 `session()` / `templateMapper()` / `flexMapper()` / `toSQL()` 四个方法。其余组件通过 **protected 钩子**覆写定制：

```java
public class MyDriveFactory extends DefaultDriveFactory {
    public MyDriveFactory(DataSource ds, List<String> tablePackages, List<String> mapperPackages) {
        super(ds, tablePackages, mapperPackages);
    }

    @Override
    protected Inject[] injects() {
        return new Inject[]{new TenantInject(new MyTenantHandler())};
    }

    @Override
    protected Listener[] listeners() {
        return new Listener[]{new DebugListener()};
    }

    @Override
    protected Cache cache() {
        return new MemoryCache();
    }
}
```

::: info
`injects()` / `listeners()` / `cache()` / `sequence()` / `toSQL()` 等钩子都是 `protected`，对外可见的 public 方法只有四个接口方法加 `transactionFactory()`。无容器模式使用 `DriveSessionHolder` 与 `DriveTransactionFactory`，需要手动 commit / rollback。
:::

## 按需引入的模块

| 能力 | 额外依赖 |
| --- | --- |
| `JdbcMapper`（不翻译 SQL） | `dream-orm-jdbc`，且需自行注册 `DefaultJdbcMapper` |
| 代码生成器 | `dream-orm-generator` |
| TDengine 时序库 | `dream-orm-tdengine` + 对应 JDBC 驱动 |
| Solon 接入 | `dream-orm-solon-plugin`（替代 starter） |

## 相关

- [配置项总表](/reference/config)
- [架构与执行链路](/guide/architecture)
- [事务](/plugin/transaction)
