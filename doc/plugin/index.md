---
description: "Inject 接口、六种内置治理插件与三种启用方式，以及注入链的执行顺序。"
---

# 插件启用方式

dream-orm 的治理能力全部实现 `com.dream.system.inject.Inject` 接口：

```java
public interface Inject {
    void inject(MethodInfo methodInfo);
}
```

`Inject` 在 **SQL 编译阶段改写抽象树**，而不是拦截最终 SQL 字符串。因此分页、多租户、逻辑删除、数据权限等对 `@Sql` 手写 SQL 同样生效。

## 六种内置插件

| 插件 | 能力 | 详情 |
| --- | --- | --- |
| `TenantInject` | 多租户 | [多租户](/plugin/tenant) |
| `PermissionInject` | 数据权限 | [数据权限](/plugin/permission) |
| `LogicInject` | 逻辑删除 | [逻辑删除](/plugin/logic-delete) |
| `VersionInject` | 乐观锁 | [乐观锁](/plugin/version) |
| `DynamicInject` | 动态表名 | [动态表名](/plugin/dynamic) |
| `TransformInject` | 关键字转义 | [关键字转义](/plugin/transform) |

此外字段拦截（脱敏、加密、一对一）走 `@Processor` + `ActionProcessor`，见 [字段拦截](/plugin/processor)；分片路由走 `ShardListener`，见 [多数据源与分片](/plugin/datasource)。

::: info
源码里**没有** `ShardInject`，也没有 `@IgnoreTenant` 注解。跳过租户需要覆写 `TenantHandler.isTenant(...)`。
:::

## 三种启用方式

### 方式一：注册为 Bean（推荐）

```java
@Bean
public Inject[] injects() {
    return new Inject[]{
            new TenantInject(new MyTenantHandler()),
            new LogicInject(new MyLogicHandler())
    };
}
```

Spring Boot 侧由 `injectFactory(@Autowired(required = false) Inject... injects)` 收集 `Inject` Bean；Solon 插件提供了默认的空 `Inject[]` Bean 用于覆盖。这种方式可以注入业务依赖（如登录上下文），最灵活。

### 方式二：配置文件指定类名

```yaml
dream:
  injects:
    - com.example.MyTenantInject
    - com.example.MyLogicInject
```

框架通过反射 `loadClass` + `create` 实例化，因此类必须有**无参构造**。

### 方式三：自定义 InjectFactory

```java
@Bean
public InjectFactory injectFactory() {
    DefaultInjectFactory factory = new DefaultInjectFactory();
    factory.addInjects(new Inject[]{new TenantInject(new MyTenantHandler())});
    return factory;
}
```

`InjectFactory` 只有两个方法：`void addInjects(Inject... injects)` 与 `void inject(MethodInfo)`。

::: danger 旧文档里的方法名是错的
部分旧页面写 `injectFactory.injects(...)` —— 源码中**没有**这个方法，正确名称是 `addInjects(Inject...)`。
:::

注册自定义 `DialectFactory` / `InjectFactory` / `CacheFactory` 等工厂 Bean 时，自动装配的同名 Bean 会因 `@ConditionalOnMissingBean` 被跳过，因此「方式三」会接管整条注入链，建议用 `DefaultInjectFactory` 作为基类。

## 注入链顺序

`DefaultInjectFactory` 构造时按固定顺序注册四个系统注入器：

```text
ActionInject → AnnotationInject → PageInject(true) → ScanInject
```

`addInjects()` 加入自定义插件后，会把 `PageInject` 与 `ScanInject` **移到末尾**，保证分页与表扫描看到的是插件改写后的完整语句。

## 不使用容器

覆写 `DefaultDriveFactory` 的钩子（注意是 `protected`）：

```java
public class MyDriveFactory extends DefaultDriveFactory {
    @Override
    protected Inject[] injects() {
        return new Inject[]{new TenantInject(new MyTenantHandler())};
    }
}
```

## 相关

- [架构与执行链路](/guide/architecture)
- [配置项总表](/reference/config)
- [字段拦截](/plugin/processor)
