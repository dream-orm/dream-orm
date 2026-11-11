---
description: "历史性能对比数据与口径说明。"
---

# 性能对比

::: warning 数据口径
以下为项目早期保留的**历史测试结果**，测试用例改编自 MyBatis-Flex 的性能对比工程（在其基础上移除了 JSON typeHandler，加入 dream-orm 的测试代码）。它反映的是当时版本与当时的机器环境，**不代表当前 1.4.3 的实测表现**，也不构成任何性能承诺。如需严谨结论，请在自己的硬件、数据量与数据库上重新压测。
:::

## 测试项

| 用例 | 含义 |
| --- | --- |
| `SelectOne` | 按主键查询单条 |
| `SelectTop10` | 查询前 10 条集合 |
| `Paginate` | 分页查询 |

稳定轮次（预热后）的耗时区间，单位 ms，数值越小越好：

| 用例 | dream-orm | MyBatis-Flex | MyBatis-Plus (Lambda) | MyBatis-Plus |
| --- | --- | --- | --- | --- |
| SelectOne | 29 – 35 | 50 – 55 | 580 – 727 | 563 – 633 |
| SelectTop10 | 35 – 41 | 70 – 86 | 582 – 670 | 568 – 627 |
| Paginate | 25 – 38 | 67 – 77 | — | 579 – 612 |

首轮（含 JIT 预热与类加载）波动较大，例如 `SelectOne` 首轮 dream-orm 约 301ms、Flex 约 711ms、Plus 约 1370ms，因此表中只取预热后的稳定轮次。

## 为什么会有差距

从实现上看，主要有三点：

1. **零第三方依赖**：不需要经过 MyBatis 的 `SqlSession`、插件链与 OGNL 表达式求值。
2. **编译结果复用**：`MethodInfo` 与部分 `@函数` 的编译结果可以复用（`@Fetch` 的 `reuse` 默认即为 `true`）。
3. **手写映射与轻量抽象树**：`ReflectUtil` 手写 getter/setter 访问，结果映射与 SQL 渲染路径较短。

## 自己压测时请注意

- 打开 `DebugListener` 会打印 SQL，压测时应关闭；
- 缓存（尤其 session cache）会显著影响重复查询结果，按需统一开关；
- 分页场景务必分别统计「COUNT 查询」与「数据查询」；
- 对比前统一连接池配置、预热轮次与数据量。

## 相关

- [功能对比](/guide/comparison)
- [缓存](/plugin/cache)
- [最佳实践与常见问题](/question/)
