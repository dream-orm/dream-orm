<p align="center">
  <img src="./doc/public/logo.png" alt="dream-orm" width="220">
</p>

# dream-orm

一个以 SQL 抽象语法树为核心的 Java ORM 框架。你可以继续使用熟悉的 MySQL 语法、Mapper 接口、模板调用或链式 API，再由 dream-orm 转换为目标数据库方言。

<p align="center">
  <a href="https://search.maven.org/search?q=dream-orm">
    <img src="https://img.shields.io/maven-central/v/io.github.dream-orm/dream-orm?label=Maven%20Central" alt="Maven Central">
  </a>
  <a href="LICENSE">
    <img src="https://img.shields.io/badge/license-Apache%202.0-blue" alt="Apache 2.0">
  </a>
  <img src="https://img.shields.io/badge/Java-8%2B-orange" alt="Java 8+">
  <img src="https://img.shields.io/badge/Spring%20Boot-2.7%20%7C%203.x%20%7C%204.x-6DB33F" alt="Spring Boot 2.7, 3.x and 4.x">
  <a href="https://github.com/noear/solon">
    <img src="https://img.shields.io/badge/Solon-3.x-0A84FF" alt="Solon 3.x">
  </a>
  <a href="https://github.com/dream-orm/dream-orm">
    <img src="https://img.shields.io/github/stars/dream-orm/dream-orm.svg?logo=github" alt="GitHub stars">
  </a>
</p>

## 核心能力

- **SQL 方言翻译**：以 MySQL 语法描述查询，统一转换为 PostgreSQL、Oracle、SQL Server、达梦、ClickHouse、IoTDB 或 TDengine 方言。
- **统一 SQL 执行链路**：Mapper、模板、Flex 链式 API 与原生 JDBC 共用 SQL 解析、参数绑定、执行、映射和事务能力。
- **轻量内核**：核心解析、模板和系统模块不依赖 Spring、MyBatis 等第三方运行时库，容器能力由独立 starter 提供。
- **多种开发方式**：支持 `@Mapper` 接口、`TemplateMapper`、编译期生成的链式字段 API，以及 `JdbcMapper` 原生 SQL。
- **扩展能力**：提供多租户、数据权限、逻辑删除、乐观锁、动态表名、分页、缓存、监听器和自定义 SQL 函数。
- **测试工程独立**：全部正式测试集中在 `dream-orm-tests`，同时覆盖 Spring Boot 2.7、3.2、4.2 和 H2 端到端场景。

## 模块

| 模块 | 说明 |
| --- | --- |
| `dream-orm-antlr` | SQL 解析、抽象语法树、函数和方言翻译 |
| `dream-orm-util` | 反射、对象包装、资源扫描和公共数据结构 |
| `dream-orm-system` | 编译、执行、映射、缓存、类型转换、事务和 Mapper 核心 |
| `dream-orm-template` | 注解模板、条件、校验、参数包装和主键策略 |
| `dream-orm-flex` | 链式查询定义和编译期字段生成 |
| `dream-orm-jdbc` | 不经过方言翻译的 `JdbcMapper` 与行映射 |
| `dream-orm-mate` | 多租户、权限、逻辑删除、乐观锁和动态表名插件 |
| `dream-orm-drive` | 无容器装配、事务管理、版本缓存和监听器 |
| `dream-orm-spring-boot-starter` | Spring Boot 2.7 / 3.x / 4.x 自动配置 |
| `dream-orm-solon-plugin` | Solon 3.x 插件与自动配置 |
| `dream-orm-tdengine` | TDengine 方言、函数和时序链式查询 |
| `dream-orm-generator` | 根据数据库元数据生成实体、视图、Service 和 Controller |
| `dream-orm-tests` | 统一自动化测试与启动冒烟测试，不发布为制品 |

## 引入依赖

Spring Boot 项目引入 starter：

```xml
<dependency>
    <groupId>io.github.dream-orm</groupId>
    <artifactId>dream-orm-spring-boot-starter</artifactId>
    <version>1.4.3</version>
</dependency>
```

Solon 项目使用：

```xml
<dependency>
    <groupId>io.github.dream-orm</groupId>
    <artifactId>dream-orm-solon-plugin</artifactId>
    <version>1.4.3</version>
</dependency>
```

项目版本、JDK 与 Spring Boot 版本对应关系：

| 场景 | 要求 |
| --- | --- |
| 默认构建 | JDK 8+，Spring Boot 2.7 |
| Spring Boot 3 | JDK 17+，使用 `-Pspring-boot-3` 验证或构建 |
| Spring Boot 4 | JDK 17+，使用 `-Pspring-boot-4` 验证或构建 |
| Solon | Solon 3.x |

## Spring Boot 快速开始

推荐采用与业务项目一致的 `DreamConfig + starter` 架构：应用侧显式配置主数据源、扫描包、主键策略和扩展组件，starter 自动补齐其余默认 Bean。

### 1. 启动类

```java
@EnableFlexAPT // 仅在使用链式字段 API 时需要
@SpringBootApplication
@Import(DreamConfig.class)
public class DemoApplication {
    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }
}
```

`@EnableFlexAPT` 的完整类名是 `com.dream.flex.annotation.EnableFlexAPT`，旧名称 `@FlexAPT` 已不存在。

### 2. DreamConfig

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
        return new AutoIncrementSequence();
    }

    @Bean
    public static ConfigurationBean configurationBean() {
        List<String> packages = Arrays.asList("com.example.demo");
        return new ConfigurationBean(packages, packages);
    }

    @Bean
    public Inject[] injects() {
        return new Inject[0];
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

`ConfigurationBean` 实现了 `BeanDefinitionRegistryPostProcessor`，因此它的 `@Bean` 方法使用 `static`，避免配置类被过早实例化，也兼容 Spring Boot 3 和 Spring Boot 4。

### 3. 应用配置

```yaml
spring:
  datasource:
    master:
      jdbc-url: jdbc:mysql://127.0.0.1:3306/demo
      driver-class-name: com.mysql.cj.jdbc.Driver
      username: root
      password: change-me

dream:
  toSQL: com.dream.antlr.sql.ToPostgreSQL
  cache: com.dream.system.cache.MemoryCache
  listeners:
    - com.dream.drive.listener.DebugListener
```

如果不想在 `DreamConfig` 中手动指定扫描包，也可以使用 `dream.tablePackages` 和 `dream.mapperPackages`。

### 4. 表、视图与 Mapper

```java
@Table("account")
public class Account {
    @Id
    @Column("id")
    private Long id;

    @Column("name")
    private String name;

    @Column("age")
    private Integer age;

    // 省略 getter / setter
}

@View(Account.class)
public class AccountView {
    private Long id;
    private String name;
    private Integer age;

    // 省略 getter / setter
}

@Mapper
public interface AccountMapper {
    @Sql("select @*() from account where id=@?(id)")
    AccountView selectById(@Param("id") Long id);
}
```

### 5. 使用

```java
@Service
public class AccountService {
    @Autowired
    private AccountMapper accountMapper;

    public AccountView find(Long id) {
        return accountMapper.selectById(id);
    }
}
```

Spring Boot 会自动注册并注入扫描到的 `@Mapper` 接口。

## 查询方式

| 方式 | 入口 | 适用场景 |
| --- | --- | --- |
| Mapper 接口 | `@Mapper`、`@Sql`、`@Provider` | 接口化和注解驱动的固定 SQL |
| 注解模板 | `TemplateMapper` | 根据表、视图和条件对象执行增删改查 |
| Flex 链式 API | `@EnableFlexAPT`、`FlexMapper` | 编译期类型安全的 SQL 构建和动态条件 |
| 原生 JDBC | `JdbcMapper` | 不翻译 SQL，直接控制原生语句和行映射 |

SQL 方言转换示例：

```java
@Sql("select ifnull(name, 'unknown') from account where age >= @?(age)")
List<String> selectNames(@Param("age") int age);
```

同一段 MySQL 风格语法会在 PostgreSQL、Oracle、SQL Server 等目标方言中生成对应函数、标识符引用和分页语句。

## 无容器接入

不使用 Spring 或 Solon 时，可以直接使用 `DefaultDriveFactory`：

```java
DefaultDriveFactory factory = new DefaultDriveFactory(
        dataSource,
        Arrays.asList("com.example.demo"),
        Arrays.asList("com.example.demo")
);

TemplateMapper templateMapper = factory.templateMapper();
FlexMapper flexMapper = factory.flexMapper();
Session session = factory.session();
```

## 构建与测试

运行完整构建和默认测试：

```bash
mvn test
```

仅运行统一测试模块及其依赖：

```bash
mvn -pl dream-orm-tests -am test
```

运行 Spring Boot 2.7 启动测试：

```bash
mvn -pl dream-orm-tests -am \
  -Dtest=SpringBootStarterSmokeTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

使用 JDK 17 运行 Spring Boot 3.2 启动测试：

```bash
mvn -Pspring-boot-3 -pl dream-orm-tests -am \
  -Dtest=SpringBootStarterSmokeTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

使用 JDK 17 运行 Spring Boot 4.2 启动测试：

```bash
mvn -Pspring-boot-4 -pl dream-orm-tests -am \
  -Dtest=SpringBootStarterSmokeTest \
  -Dsurefire.failIfNoSpecifiedTests=false test
```

启动测试会验证 `DreamConfig`、自动配置、包扫描、Mapper 注册、H2 读写以及 Spring 事务提交和回滚。

## 文档

- [文档首页](doc/index.md)
- [框架概览](doc/guide/index.md)
- [快速开始](doc/guide/quick-start.md)
- [集成方式](doc/guide/integration.md)
- [链式操作](doc/usage/flex.md)
- [模板操作](doc/usage/template.md)
- [原生 JDBC](doc/usage/jdbc.md)
- [SQL 条件](doc/reference/conditions.md)
- [参数校验](doc/reference/validation.md)
- [配置项](doc/reference/config.md)
- [插件与治理](doc/plugin/index.md)
- [升级日志](doc/change-log/index.md)

## 参与贡献

1. 从最新代码创建功能分支。
2. 在 `dream-orm-tests` 中补充单元测试、契约测试或启动测试。
3. 运行 `mvn test`，如涉及 Spring Boot 3 / 4，再执行对应的 `-Pspring-boot-3` / `-Pspring-boot-4` 启动测试。
4. 提交 Pull Request，并说明兼容性和行为变化。

问题与缺陷请通过 [GitHub Issues](https://github.com/dream-orm/dream-orm/issues) 提交。

## License

[Apache License 2.0](LICENSE)
