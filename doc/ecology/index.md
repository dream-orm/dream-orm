---
description: "dream-orm 的官方模块、容器适配、示例工程与社区入口。"
---

# 生态

dream-orm 主体保持零第三方依赖，周边能力以独立模块提供，按需引入。

## 容器适配

| 项目 | 说明 |
| --- | --- |
| [Spring Boot Starter](/guide/integration) | `dream-orm-spring-boot-starter`，兼容 Spring Boot 2.7 / 3.x / 4.x |
| [Solon 插件](/guide/integration) | `dream-orm-solon-plugin`，适配 Solon 3.x |
| [无容器接入](/guide/integration) | `DefaultDriveFactory`，手动装配全部组件 |

## 能力扩展

| 模块 | 说明 |
| --- | --- |
| [代码生成器](/expand/generator) | `dream-orm-generator`，按表生成实体、视图、Service、Controller |
| [TDengine 时序库](/expand/tdengine) | `dream-orm-tdengine`，时序方言与链式 API |
| [原始 SQL](/usage/jdbc) | `dream-orm-jdbc`，`JdbcMapper` 不翻译执行 |
| [治理插件](/plugin/) | `dream-orm-mate`，多租户、数据权限、逻辑删除、乐观锁、动态表名等 |

## 自动化测试

仓库使用 `dream-orm-tests` 统一维护自动化测试。该模块覆盖 SQL 方言、模板、Flex、JDBC、驱动、Spring/Solon 配置、TDengine、代码生成器，以及基于 H2 的完整读写链路。

需要使用其他数据库验证时，可按模块约定把用例命名为 `*IT`，并通过 `integration` profile 执行。

## 社区

- GitHub：<https://github.com/dream-orm/dream-orm>
- Gitee：<https://gitee.com/moxiaoai/dream-orm>
- [升级日志](/change-log/) · [用户](/users/) · [交流群](/guide/exchange)
