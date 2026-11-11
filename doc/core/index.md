---
description: "核心概念章节总览：表类与视图、字段映射、主键、分页、方言。"
---

# 核心概念

这一组解释框架「怎么理解你的类和 SQL」，是排查映射、主键、分页、翻译类问题的前置知识。

| 页面 | 你会搞清楚 |
| --- | --- |
| [表类与视图类](/core/table-view) | `@Table` 与 `@View` 各管什么，表类字段为什么要写 `@Column` |
| [字段映射规则](/core/mapping) | 属性名匹配的规则、`@Value` / `@Fetch` 的差异、最容易踩的同名坑 |
| [主键与主键策略](/core/sequence) | `@Id` 复合主键、五种 `Sequence` 实现、`insert` 与 `insertFetchKey` |
| [分页](/core/page) | `Page` 对象、四种分页入口、`PageInject` → `PageHandler` → `PageAction` |
| [方言与 SQL 翻译](/core/dialect) | 为什么统一写 MySQL 语法、注入与翻译的先后关系 |

## 一条主线

```text
类与注解 → MethodInfo → 抽象树 → 注入插件 → 方言翻译 → 最终 SQL
```

先看 [架构与执行链路](/guide/architecture) 建立整体印象，再回来读这一组会更顺。
