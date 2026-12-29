---
description: "用 Spring Boot 从零跑通 dream-orm：建表、依赖、配置、实体、四种查询与 SQL 日志。"
---

# 快速开始

下面用一张 `account` 表跑通最小闭环；同类的 H2 读写链路由 `dream-orm-tests` 持续验证。

## 前置条件

- JDK 8+ 与 Maven
- 一个关系型数据库（示例用 MySQL 语法，H2 亦可）
- Spring Boot 项目，已按常规方式配置好 `DataSource`

## 1. 建表

```sql
create table account
(
    id        bigint       not null primary key,
    name      varchar(30),
    age       int,
    email     varchar(50),
    tenant_id int,
    dept_id   int,
    del_flag  int default 0
);
```

## 2. 引入依赖

```xml
<dependency>
    <groupId>io.github.dream-orm</groupId>
    <artifactId>dream-orm-spring-boot-starter</artifactId>
    <version>1.5.0</version>
</dependency>
```

::: tip
`groupId` 使用 `io.github.dream-orm`。
:::

## 3. 配置扫描包与 SQL 日志

```yaml
spring:
  datasource:
    driver-class-name: com.mysql.cj.jdbc.Driver
    url: jdbc:mysql://localhost:3306/demo
    username: root
    password: 123456

dream:
  tablePackages:
    - com.example.demo
  mapperPackages:
    - com.example.demo
  listeners:
    - com.dream.drive.listener.DebugListener
```

- `tablePackages`：扫描 `@Table` 实体类
- `mapperPackages`：扫描 `@Mapper` 接口，扫描后自动注册为 Bean，可直接 `@Autowired`
- `listeners`：`DebugListener` 输出最终 SQL、参数与耗时，开发期建议开启

::: info
`tablePackages` / `mapperPackages` 由 `com.dream.boot.bean.ConfigurationBean` 通过 `Environment` 按索引读取，不是标准的 JavaBean 属性绑定；写成 YAML 列表即可。也可以完全不配置，改为注册一个 `ConfigurationBean` Bean（见[集成方式](/guide/integration)）。
:::

## 4. 定义表类与视图类

```java
import com.dream.system.annotation.Column;
import com.dream.system.annotation.Id;
import com.dream.system.annotation.Table;

@Table("account")
public class Account {
    @Id
    @Column("id")        private Integer id;
    @Column("name")      private String name;
    @Column("age")       private Integer age;
    @Column("email")     private String email;
    @Column("tenant_id") private Integer tenantId;
    @Column("dept_id")   private Integer deptId;
    @Column("del_flag")  private Integer delFlag;
    // getter / setter 省略
}
```

```java
import com.dream.system.annotation.Value;
import com.dream.system.annotation.View;

@View(Account.class)
public class AccountView {
    private Integer id;
    private String name;
    private Integer age;
    private String email;

    /** 固定值列：查询时以常量形式出现在 select 中 */
    @Value("123")
    private String ap;
    // getter / setter 省略
}
```

表类描述「这张表有哪些字段」，视图类描述「本次操作需要哪些字段」。字段按**属性名**与表字段匹配，匹配不上就忽略，详见 [字段映射规则](/core/mapping)。

## 5. 启动类

```java
import com.dream.flex.annotation.EnableFlexAPT;
import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;

@EnableFlexAPT   // 仅在使用链式操作时需要，编译期生成字段定义类
@SpringBootApplication
public class DemoApplication {
    public static void main(String[] args) {
        SpringApplication.run(DemoApplication.class, args);
    }
}
```

::: warning
`@EnableFlexAPT` 的完整类名是 `com.dream.flex.annotation.EnableFlexAPT`。
:::

## 6. 写第一种查询

```java
import com.dream.system.annotation.Mapper;
import com.dream.system.annotation.Param;
import com.dream.system.annotation.Sql;

@Mapper
public interface AccountMapper {
    @Sql("select @*() from account where id=@arg(id)")
    AccountView selectById(@Param("id") Integer id);
}
```

`@*()` 按返回值类型推导查询列，`@arg(id)` 生成预编译占位符。更多写法见 [Mapper 接口操作](/usage/mapper) 与 [内置 @函数](/reference/functions)。

四种入口各来一例：

```java
// ① Mapper 接口
AccountView one = accountMapper.selectById(1);

// ② 模板操作：不需要写 SQL
AccountView byId = templateMapper.selectById(AccountView.class, 1);
Page<AccountView> page = templateMapper.selectPage(
        AccountView.class, new AccountCondition(), new Page<>(1, 10));

// ③ 链式操作（需要 @EnableFlexAPT）
import static com.dream.flex.def.FunctionDef.*;
import static com.example.demo.def.AccountDef.account;

QueryDef query = select(account.id, account.name)
        .from(account)
        .where(account.id.eq(1));
AccountView flexOne = flexMapper.selectOne(query, AccountView.class);

// ④ 不翻译的原始 SQL（需引入 dream-orm-jdbc 并注册 JdbcMapper）
List<AccountView> rows = jdbcMapper.queryForList(
        "select * from account where age > ?", AccountView.class, 18);
```

## 7. 看最终 SQL

`DebugListener` 输出四行（`\n` 换行）：

```text
ID：com.example.demo.mapper.AccountMapper.selectById
语句：select `account`.`id`,`account`.`name` from `account` where id=?
参数：[1]
用时：3ms
```

打印的是**插件注入 + 方言翻译之后**的 SQL，是排查问题的第一现场。想接到 logback 等日志框架，继承 `DebugListener` 覆写 `protected void info(String)` / `protected void error(String)` 即可，见 [Listener 与 SQL 日志](/observe/listener)。

## 下一步

- [账号管理 CRUD 教程](/tutorial/account-crud)：在最小闭环上补齐校验、详情、修改、删除和错误处理
- [条件查询与分页教程](/tutorial/query-and-page)：完成真实列表页常见的可选条件与稳定分页
- [多租户与逻辑删除教程](/tutorial/tenant-and-logic-delete)：让同一套业务 SQL 自动接入治理插件
- [核心概念](/core/table-view)：表类、视图类、字段映射、主键、分页、方言
- [插件与治理](/plugin/)：多租户、逻辑删除、缓存
- [最佳实践与常见问题](/question/)：踩坑清单与报错定位
