---
description: "Listener 接口、三种注册方式、DebugListener 的真实输出格式与自定义监听器示例。"
---

# Listener 与 SQL 日志

`Listener` 包在执行器外层，能看到「最终 SQL + 参数 + 结果」，是日志、审计、耗时统计、分片路由的统一扩展点。

## Listener 接口

`com.dream.system.core.listener.Listener` 只有三个方法，**都没有 default 实现**：

```java
public interface Listener {
    void before(MappedStatement mappedStatement, Session session);
    void afterReturn(Object result, MappedStatement mappedStatement, Session session);
    void exception(Throwable e, MappedStatement mappedStatement, Session session);
}
```

`ListenerExecutor` 的执行顺序：所有 `before` → 内层执行器 → 所有 `afterReturn`；异常时走 `exception`。它位于 `JdbcExecutor` 外层，因此监听器运行在事务上下文内，可以安全使用同一个 `Session`。

## 三种注册方式

与 `Inject` 一致：

```java
// ① 注册为 Bean（推荐）
@Bean
public Listener[] listeners() {
    return new Listener[]{new DebugListener()};
}
```

```yaml
# ② 配置文件指定类名（要求无参构造）
dream:
  listeners:
    - com.dream.drive.listener.DebugListener
```

```java
// ③ 自定义 ListenerFactory
@Bean
public ListenerFactory listenerFactory() {
    DefaultListenerFactory factory = new DefaultListenerFactory();
    factory.listeners(new DebugListener());
    return factory;
}
```

`ListenerFactory` 只有 `void listeners(Listener... listeners)` 与 `Listener[] getListeners()`；`DefaultListenerFactory` 是默认实现。

## DebugListener

全名 `com.dream.drive.listener.DebugListener`，输出**四行**（用 `\n` 连接后一次打印）：

```text
ID：com.example.demo.mapper.AccountMapper.selectById
语句：select `account`.`id`,`account`.`name` from `account` where id=?
参数：[1]
用时：3ms
```

实现细节：

| 项 | 说明 |
| --- | --- |
| `before()` | 在 `MappedStatement` 上记录开始时间戳 |
| `afterReturn()` | 调用 `after()` 输出四行 |
| `exception()` | 先用 `error("异常：" + e.getMessage())` 输出到 `System.err`，再输出四行 |
| `info(String)` / `error(String)` | **`protected`**，默认分别是 `System.out.println` / `System.err.println` |
| 打印内容 | `mappedStatement.getId()`、`getSql()`、`getMappedParamList()` 映射出的参数列表、耗时（带 `ms`） |

::: info
旧文档示例首行写的是「方法：xxx」，当前代码输出的是「ID：」；SQL 是**插件注入 + 方言翻译之后**的最终语句。
:::

接到自己的日志框架：

```java
@Slf4j
public class AppDebugListener extends DebugListener {
    @Override
    protected void info(String msg) {
        log.info(msg);
    }

    @Override
    protected void error(String msg) {
        log.error(msg);
    }
}
```

## 自定义监听器示例

```java
public class SlowSqlListener implements Listener {
    @Override
    public void before(MappedStatement mappedStatement, Session session) {
        mappedStatement.put("start", System.currentTimeMillis());
    }

    @Override
    public void afterReturn(Object result, MappedStatement mappedStatement, Session session) {
        long cost = System.currentTimeMillis() - (long) mappedStatement.get("start");
        if (cost > 500) {
            log.warn("慢 SQL({}ms)：{}", cost, mappedStatement.getSql());
        }
    }

    @Override
    public void exception(Throwable e, MappedStatement mappedStatement, Session session) {
        log.error("SQL 执行异常：" + mappedStatement.getSql(), e);
    }
}
```

::: tip
`MappedStatement` 还提供 `getTableSet()`、`getUniqueKey()`、`getMethodKey()` 等信息，缓存与审计都基于它们工作。
:::

## 相关

- [数据变更审计](/observe/audit)
- [多数据源与分片](/plugin/datasource)
- [最佳实践与常见问题](/question/)
