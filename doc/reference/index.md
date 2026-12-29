---
description: "SQL 风格、DDL 语法、方言矩阵、SQL 函数、注解手册与配置项速查表总览。"
---

# 参考手册

需要查 MySQL 风格语法、DDL 语法、目标方言边界、SQL 函数映射、注解属性、`@函数` 参数或配置项时来这里。

| 页面 | 内容 |
| --- | --- |
| [MySQL 语法与支持范围](/reference/sql-compatibility) | 查询、DML、表达式、JSON、锁、`LOAD DATA`、`SELECT INTO` 与当前边界 |
| [MySQL 跨库翻译](/reference/mysql-to-dialects) | 用完整 SQL 说明 MySQL 语法与函数在各数据库中如何保留、转换或拒绝 |
| [方言兼容矩阵](/reference/dialect-matrix) | MySQL、SQLite、PostgreSQL、Oracle、SQL Server、达梦、ClickHouse 与时序方言的功能边界 |
| [DDL 语法与类型映射](/reference/ddl) | 建表、改表、索引、删表、截断、类型映射、执行方式与各方言能力边界 |
| [SQL 函数映射](/reference/sql-functions) | 专门函数节点、常用方言映射、JSON/全文函数与通用函数透传 |
| [类型处理器](/reference/type-handler) | 内置 Java/JDBC 类型、NULL 绑定、日期时间、数组编码与自定义处理器 |
| [全量注解索引](/reference/annotations-index) | 全部公开注解、所属包、用途与详细页面入口 |
| [表与视图注解](/reference/annotations-model) | `@Table` / `@View` / `@Id` / `@Column` / `@Value` / `@Fetch` |
| [Mapper 接口注解](/reference/annotations-mapper) | `@Mapper` / `@Sql` / `@Param` / `@Provider` / `@PageQuery` / `@Processor` |
| [条件与排序](/reference/conditions) | `@Conditional` / `@Sort` 与 15 个内置条件类 |
| [数据填充与校验](/reference/validation) | 12 个校验注解、`@Validated`、`@Wrap` 与 `Wrapper` |
| [内置 @函数](/reference/functions) | 13 个 `@函数` 的实现、参数形式与注意事项 |
| [配置项总表](/reference/config) | 全部 9 个 `dream.*` 配置项与完整 YAML 示例 |

## 当前类名与入口

```text
@EnableFlexAPT  com.dream.flex.annotation.EnableFlexAPT
ToMySQL         com.dream.antlr.sql.ToMySQL
TypeHandler     由 TypeHandlerFactory 按字段类型选择
```

完整排错见[最佳实践与常见问题](/question/)。
