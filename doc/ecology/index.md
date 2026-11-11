---
description: "dream-orm 的官方模块、容器适配、示例工程与社区入口。"
---

# 生态

dream-orm 主体保持零第三方依赖，周边能力以独立模块提供，按需引入。

## 容器适配

| 项目 | 说明 |
| --- | --- |
| [Spring Boot Starter](/guide/integration) | `dream-orm-spring-boot-starter`，兼容 Spring Boot 2.x / 3.x |
| [Solon 插件](/guide/integration) | `dream-orm-solon-plugin`，适配 Solon 3.x |
| [无容器接入](/guide/integration) | `DefaultDriveFactory`，手动装配全部组件 |

## 能力扩展

| 模块 | 说明 |
| --- | --- |
| [代码生成器](/expand/generator) | `dream-orm-generator`，按表生成实体、视图、Service、Controller |
| [TDengine 时序库](/expand/tdengine) | `dream-orm-tdengine`，时序方言与链式 API |
| [原始 SQL](/usage/jdbc) | `dream-orm-jdbc`，`JdbcMapper` 不翻译执行 |
| [治理插件](/plugin/) | `dream-orm-mate`，多租户、数据权限、逻辑删除、乐观锁、动态表名等 |

## 示例工程

仓库中的 `dream-orm-hello-world` 目录包含多个可运行示例：

| 子模块 | 内容 |
| --- | --- |
| `dream-orm-hello-world-h2` | H2 内存库，覆盖 Mapper、模板、链式、条件、校验、审计等最完整示例 |
| `dream-orm-hello-springboot3` | Spring Boot 3 + 雪花主键 + 业务分层示例 |
| `dream-orm-hello-world-solon` | Solon 容器接入 |
| `dream-orm-hello-world-jdbc` | 多数据源配置示例 |
| `dream-orm-hello-world-generator` | 代码生成器调用示例 |
| `dream-orm-hello-world-tdengine` | TDengine 接入配置（测试类当前被注释） |

::: warning
示例父 pom 使用 `dream-orm.version = 1.4.2`，`hello-springboot3` 写死 `1.4.0`，均落后于根 pom 的 `1.4.3`。看示例的写法即可，版本请以当前发布版为准。
:::

## 社区

- GitHub：<https://github.com/dream-orm/dream-orm>
- Gitee：<https://gitee.com/moxiaoai/dream-orm>
- [升级日志](/change-log/) · [用户](/users/) · [交流群](/guide/exchange)
