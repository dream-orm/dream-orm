---
description: "监听器与数据变更审计章节总览。"
---

# 监听器与审计

`Listener` 包在执行器外层，能看到最终 SQL、参数、结果与异常，是日志、审计、耗时统计、分片路由的统一扩展点。

| 页面 | 内容 |
| --- | --- |
| [Listener 与 SQL 日志](/observe/listener) | 接口三个方法、三种注册方式、`DebugListener` 的真实输出格式 |
| [数据变更审计](/observe/audit) | `AbstractAuditListener` 的 `handle` 签名、脏字段对比、拦截钩子 |

## 三步排查法

```text
① 打开 DebugListener 看最终 SQL 与参数
② 确认插件的注入结果
③ 确认方言翻译结果
```

```yaml
dream:
  listeners:
    - com.dream.drive.listener.DebugListener
```

相关：[架构与执行链路](/guide/architecture) · [多数据源与分片](/plugin/datasource) · [事务](/plugin/transaction)
