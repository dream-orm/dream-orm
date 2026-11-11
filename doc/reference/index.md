---
description: "注解手册、内置 @函数与配置项速查表总览。"
---

# 参考手册

需要查某个注解属性、某个 `@函数` 的参数形式，或者某个配置项时来这里。

| 页面 | 内容 |
| --- | --- |
| [表与视图注解](/reference/annotations-model) | `@Table` / `@View` / `@Id` / `@Column` / `@Value` / `@Fetch` |
| [Mapper 接口注解](/reference/annotations-mapper) | `@Mapper` / `@Sql` / `@Param` / `@Provider` / `@PageQuery` / `@Processor` |
| [条件与排序](/reference/conditions) | `@Conditional` / `@Sort` 与 15 个内置条件类 |
| [数据填充与校验](/reference/validation) | 12 个校验注解、`@Validated`、`@Wrap` 与 `Wrapper` |
| [内置 @函数](/reference/functions) | 13 个 `@函数` 的实现、参数形式与注意事项 |
| [配置项总表](/reference/config) | 全部 9 个 `dream.*` 配置项与完整 YAML 示例 |

## 最常见的三个「写错」

```text
@FlexAPT          → @EnableFlexAPT
ToMYSQL           → ToMySQL
@Column(typeHandler=...) → 不存在，用 TypeHandlerFactory
```

完整对照见[最佳实践与常见问题](/question/)。
