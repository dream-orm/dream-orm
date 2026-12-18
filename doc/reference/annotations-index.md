---
description: "dream-orm 全量注解索引：类名、包名、用途与详细文档入口。"
---

# 全量注解索引

本页按源码包汇总公开注解。属性细节和示例见对应分页，包名以 1.5.0 源码为准。

## 表、视图与映射

| 注解 | 包名 | 用途 | 详见 |
| --- | --- | --- | --- |
| `@Table` | `com.dream.system.annotation` | 声明表类及表名 | [表与视图注解](/reference/annotations-model) |
| `@View` | `com.dream.system.annotation` | 声明视图类及其表类型 | [表与视图注解](/reference/annotations-model) |
| `@Id` | `com.dream.system.annotation` | 声明主键，可重复标注 | [表与视图注解](/reference/annotations-model) |
| `@Column` | `com.dream.system.annotation` | 注册数据库列及列名 | [表与视图注解](/reference/annotations-model) |
| `@Value` | `com.dream.system.annotation` | 在 `@*()` 查询中追加常量或 SQL 表达式列 | [表与视图注解](/reference/annotations-model) |
| `@Fetch` | `com.dream.system.annotation` | 声明结果映射阶段执行的关联查询 | [表与视图注解](/reference/annotations-model) |

## Mapper 与动态 SQL

| 注解 | 包名 | 用途 | 详见 |
| --- | --- | --- | --- |
| `@Mapper` | `com.dream.system.annotation` | 标记 Mapper 接口并纳入扫描 | [Mapper 接口注解](/reference/annotations-mapper) |
| `@Sql` | `com.dream.system.annotation` | 在 Mapper 方法上声明 MySQL 风格 SQL | [Mapper 接口注解](/reference/annotations-mapper) |
| `@Provider` | `com.dream.system.annotation` | 指定动态 SQL Provider | [Mapper 接口注解](/reference/annotations-mapper) |
| `@Param` | `com.dream.system.annotation` | 声明 Mapper 方法参数名 | [Mapper 接口注解](/reference/annotations-mapper) |
| `@PageQuery` | `com.dream.system.annotation` | 标记分页查询入口 | [Mapper 接口注解](/reference/annotations-mapper) |
| `@Processor` | `com.dream.system.annotation` | 声明方法处理链与 `ActionProcessor` | [Mapper 接口注解](/reference/annotations-mapper) |

## 模板条件、填充与校验

| 注解 | 包名 | 用途 | 详见 |
| --- | --- | --- | --- |
| `@Conditional` | `com.dream.template.annotation` | 把条件对象字段绑定到 `Condition` | [条件与排序](/reference/conditions) |
| `@Sort` | `com.dream.template.annotation` | 声明 ORDER BY 字段与方向 | [条件与排序](/reference/conditions) |
| `@Wrap` | `com.dream.template.annotation` | 插入/更新时填充字段 | [数据填充与校验](/reference/validation) |
| `@Validated` | `com.dream.template.annotation` | 为自定义校验注解绑定 `Validator` | [数据填充与校验](/reference/validation) |
| `@NotNull` | `com.dream.template.annotation.validate` | 非 null | [数据填充与校验](/reference/validation) |
| `@Null` | `com.dream.template.annotation.validate` | 必须为 null | [数据填充与校验](/reference/validation) |
| `@NotBlank` | `com.dream.template.annotation.validate` | 非空白字符串 | [数据填充与校验](/reference/validation) |
| `@Length` | `com.dream.template.annotation.validate` | 字符串长度范围 | [数据填充与校验](/reference/validation) |
| `@Size` | `com.dream.template.annotation.validate` | 集合/数组大小范围 | [数据填充与校验](/reference/validation) |
| `@Min` | `com.dream.template.annotation.validate` | 数值最小值 | [数据填充与校验](/reference/validation) |
| `@Max` | `com.dream.template.annotation.validate` | 数值最大值 | [数据填充与校验](/reference/validation) |
| `@Range` | `com.dream.template.annotation.validate` | 数值区间 | [数据填充与校验](/reference/validation) |
| `@Pattern` | `com.dream.template.annotation.validate` | 正则匹配 | [数据填充与校验](/reference/validation) |
| `@AssertTrue` | `com.dream.template.annotation.validate` | 必须为 true | [数据填充与校验](/reference/validation) |
| `@AssertFalse` | `com.dream.template.annotation.validate` | 必须为 false | [数据填充与校验](/reference/validation) |
| `@NotExist` | `com.dream.template.annotation.validate` | 与数据库联动的唯一性校验 | [数据填充与校验](/reference/validation) |

## 多数据源与扩展模块

| 注解 | 包名 | 用途 | 详见 |
| --- | --- | --- | --- |
| `@EnableFlexAPT` | `com.dream.flex.annotation` | 开启 Flex 字段定义 APT 生成 | [快速开始](/guide/quick-start) |
| `@EnableShare` | `com.dream.boot.share` | Spring Boot 多数据源自动配置开关 | [多数据源与分片](/plugin/datasource) |
| `@EnableShare` | `com.dream.solon.share` | Solon 多数据源自动配置开关 | [多数据源与分片](/plugin/datasource) |
| `@Share` | `com.dream.mate.share.annotation` | 指定方法使用的数据源 | [多数据源与分片](/plugin/datasource) |
| `@Tag` | `com.dream.tdengine.annotation` | 声明 TDengine Tag 字段 | [TDengine 时序库](/expand/tdengine) |

## 按包速查

```text
com.dream.flex.annotation
  @EnableFlexAPT

com.dream.system.annotation
  @Table @View @Id @Column @Value @Fetch
  @Mapper @Sql @Provider @Param @PageQuery @Processor

com.dream.template.annotation
  @Conditional @Sort @Wrap @Validated

com.dream.template.annotation.validate
  @NotNull @Null @NotBlank @Length @Size @Min @Max
  @Range @Pattern @AssertTrue @AssertFalse @NotExist

com.dream.boot.share
  @EnableShare

com.dream.solon.share
  @EnableShare

com.dream.mate.share.annotation
  @Share

com.dream.tdengine.annotation
  @Tag
```

## 相关

- [表与视图注解](/reference/annotations-model)
- [Mapper 接口注解](/reference/annotations-mapper)
- [条件与排序](/reference/conditions)
- [数据填充与校验](/reference/validation)
