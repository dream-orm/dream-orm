---
description: "dream-orm 1.5.0 的定位、设计支点、模块划分与阅读路径。"
---

# 框架概览

dream-orm 是一个 **零第三方依赖**的 Java 持久层框架，定位与 MyBatis 类似，但把 SQL 解析、方言翻译和插件化治理都做进了框架内核。

- **当前版本**：`1.5.0`，Maven 坐标 `io.github.dream-orm`
- **运行环境**：JDK 8+，Spring Boot 2.7 / 3.x / 4.x，Solon 3.x
- **许可证**：Apache-2.0

## 它解决什么问题

传统 ORM 里，「写 SQL」和「治理 SQL」往往是两套体系：注解/模板生成的 SQL 能被拦截器改写，手写 SQL 却享受不到多租户、逻辑删除、数据权限。同时换数据库要重写函数、分页和引号。

dream-orm 的做法是：**所有 SQL 先变成一棵抽象树**。

1. 你按 MySQL 语法写 SQL（`@Sql`、`@Fetch`、`@Provider`、链式 API，都一样）；
2. 插件在这棵树上追加租户条件、逻辑删除条件、分页节点；
3. 方言翻译器把树渲染成目标数据库的 SQL。

因此手写 SQL 与模板 SQL 走完全相同的链路，治理能力不会因写法不同而失效。

## 三个设计支点

### 一种 SQL 语法，多库运行

SQL 按 MySQL 语法书写，运行期由 `ToSQL` 系列方言类改写。翻译是**语句级**的抽象树渲染，不是字符串替换：

| MySQL 写法 | PostgreSQL 渲染结果 |
| --- | --- |
| `group_concat(x)` | `STRING_AGG(CAST(x AS TEXT), ',')` |
| `ifnull(a, b)` | `COALESCE(a, b)` |
| `limit 0, 10` | `LIMIT 10 OFFSET 0` |
| `` `name` `` | `"name"` |

见 [方言与 SQL 翻译](/core/dialect)。

### 插件即注入

多租户、数据权限、逻辑删除、乐观锁、动态表名、关键字转义都实现 `Inject` 接口，在编译阶段改写抽象树，对 `@Sql` 手写 SQL 同样生效。见 [插件与治理](/plugin/)。

### 四种写法，同一内核

| 入口 | 适合场景 |
| --- | --- |
| [Mapper 接口](/usage/mapper) | 贴近 MyBatis，SQL 写在 `@Sql` 注解里 |
| [模板操作](/usage/template) | 单表 CRUD 不写 SQL，由条件注解推导 |
| [链式操作](/usage/flex) | 复杂查询，编译期生成字段定义，类型安全 |
| [原始 SQL](/usage/jdbc) | 数据库特有语法，绕过翻译链路 |

## 模块划分

根 `pom.xml` 共 13 个模块，其中 12 个发布模块、1 个测试模块。`starter` 通过 `drive` 传递引入核心模块，因此常规 Spring Boot 项目**只需引入一个 starter**：

| 模块 | 作用 | 引入方式 |
| --- | --- | --- |
| `dream-orm-util` | 反射、对象包装、异常等基础工具 | starter 传递引入 |
| `dream-orm-antlr` | SQL 抽象树、@函数、各方言翻译器 | starter 传递引入 |
| `dream-orm-system` | 注解、会话、结果映射、缓存、插件抽象、分页 | starter 传递引入 |
| `dream-orm-template` | `TemplateMapper`、`IService`、条件/校验注解、主键策略 | starter 传递引入 |
| `dream-orm-flex` | `QueryDef` 等链式定义与 `FlexMapper`、APT 处理器 | starter 传递引入 |
| `dream-orm-mate` | 多租户、数据权限、逻辑删除、乐观锁、动态表名、多数据源 | starter 传递引入 |
| `dream-orm-drive` | 会话工厂装配、事务、监听器、配置属性 | starter 传递引入 |
| `dream-orm-spring-boot-starter` | Spring Boot 自动装配 | 项目入口，二选一 |
| `dream-orm-solon-plugin` | Solon 插件 | 项目入口，二选一 |
| `dream-orm-jdbc` | 不翻译 SQL 的 `JdbcMapper` | **需显式引入** |
| `dream-orm-generator` | 代码生成器 | **需显式引入** |
| `dream-orm-tdengine` | TDengine 时序库支持 | **需显式引入** |
| `dream-orm-tests` | 统一自动化测试与 Spring Boot 冒烟测试 | **不发布** |

::: warning 注意
`dream-orm-jdbc` 不在 starter 的传递依赖里，且自动装配不注册 `JdbcMapper` Bean。使用原始 SQL 能力时，需要额外引入该模块并自行注册 `DefaultJdbcMapper`，见 [不翻译的原始 SQL](/usage/jdbc)。
:::

## 阅读路径

| 你的目标 | 建议顺序 |
| --- | --- |
| 跟着示例完整走一遍 | [实战教程](/tutorial/) → [账号管理 CRUD](/tutorial/account-crud) → [条件查询与分页](/tutorial/query-and-page) |
| 先跑起来 | [快速开始](/guide/quick-start) → [Mapper 接口操作](/usage/mapper) |
| 理解原理 | [架构与执行链路](/guide/architecture) → [字段映射规则](/core/mapping) → [方言与 SQL 翻译](/core/dialect) |
| 查 SQL 能力 | [MySQL 跨库翻译](/reference/mysql-to-dialects) → [MySQL 语法与支持范围](/reference/sql-compatibility) → [方言兼容矩阵](/reference/dialect-matrix) |
| 接入治理能力 | [插件启用方式](/plugin/) → 具体插件页 → [Listener 与 SQL 日志](/observe/listener) |
| 查 API | [注解手册](/reference/annotations-model) · [内置 @函数](/reference/functions) · [配置项总表](/reference/config) |
| 做组合场景 | [组合场景](/guide/scenarios) → [测试指南](/guide/testing) |
| 排查问题 | [最佳实践与常见问题](/question/) |
