---
description: "扩展能力总览：代码生成器与 TDengine 时序库。"
---

# 扩展能力

这两块能力以独立模块提供，**不在 starter 的传递依赖里**，需要显式引入。

| 模块 | 页面 | 说明 |
| --- | --- | --- |
| `dream-orm-generator` | [代码生成器](/expand/generator) | 按表生成实体、视图、Service、Controller，模板可替换 |
| `dream-orm-tdengine` | [TDengine 时序库](/expand/tdengine) | 时序方言、`@Tag`、`FlexTdMapper` 与窗口语法 |

另有 `dream-orm-jdbc`（[原始 SQL](/usage/jdbc)）与 `dream-orm-solon-plugin`（[Solon 接入](/guide/integration)）。完整模块清单见 [框架概览](/guide/) 与 [生态](/ecology/)。
