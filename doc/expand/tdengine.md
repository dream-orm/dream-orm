---
description: "TDengine 时序库模块接入、ToTdEngine 方言、@Tag、FlexTdMapper 与时序语法关键字。"
---

# TDengine 时序库

`dream-orm-tdengine` 为 TDengine 提供方言翻译与时序专用链式 API。需显式引入模块与对应 JDBC 驱动：

```xml
<dependency>
    <groupId>io.github.dream-orm</groupId>
    <artifactId>dream-orm-tdengine</artifactId>
    <version>1.4.3</version>
</dependency>
```

```yaml
spring:
  datasource:
    driver-class-name: com.taosdata.jdbc.TSDBDriver
    url: jdbc:TAOS://127.0.0.1:6030/test

dream:
  toSQL: com.dream.tdengine.sql.ToTdEngine
  listeners:
    - com.dream.drive.listener.DebugListener
```

## 方言与标签字段

方言类 `com.dream.tdengine.sql.ToTdEngine extends ToPubSQL`，重写 `QueryStatement` / `InsertStatement` 的渲染，输出 `PARTITION BY`、窗口、`SLIMIT`、`USING ... TAGS(...)` 等 TDengine 语法。

标签字段用 `@Tag` 标注（`com.dream.tdengine.annotation.Tag`）：

```java
@Table("meters")
public class Meters {
    @Column("ts")      private Timestamp ts;
    @Column("current") private Float current;
    @Column("voltage") private Integer voltage;

    @Tag("location")   private String location;
    @Tag("groupid")    private Integer groupId;
}
```

`@Tag` 属性：`String value() default ""`、`int jdbcType() default Types.NULL`。

## 链式 API

`FlexTdMapper`（`com.dream.tdengine.mapper.FlexTdMapper`，默认实现 `DefaultFlexTdMapper`）需要自行注册：

```java
@Bean
public FlexTdMapper flexTdMapper(Session session) {
    return new DefaultFlexTdMapper(session);
}
```

时序专用的链式接口：

| 接口 | 方法 |
| --- | --- |
| `TdChainQuery` | `<T> T one(Class<T>)`、`<T> List<T> list(Class<T>)`、`<T> Page<T> page(Class<T>, Page)` |
| `TdChainInsert` | `int execute()` |

## 支持的时序语法

| 语法 | 抽象树节点 | 链式入口 |
| --- | --- | --- |
| `INTERVAL(...)` | `TdIntervalStatement` | `interval(String)` / `interval(String, String offset)` |
| `SLIDING(...)` | `TdSlidingStatement` | `sliding(String)` |
| `FILL(...)` | `TdFillStatement` | `fillNone()` / `fillValue(...)` / `fillPrev()` / `fillNull()` / `fillLinear()` / `fillNext()` / `fill(...)` |
| `PARTITION BY` | `TdPartitionStatement` | `partitionBy(String...)` / `partitionBy(ColumnDef...)` |
| `SLIMIT` / `SOFFSET` | `TdSLimitStatement` | `sLimit(Integer, Integer)` / `sOffset(Integer, Integer)` |
| `SESSION(...)` / `STATE_WINDOW(...)` | `TdWindowStatement` 内部节点 | 对应窗口方法 |

插入侧还支持 `USING`、`TAGS(...)`、`FILE`。

::: warning
`dream-orm-hello-world-tdengine` 里的 `HelloWorldTdTest.java` 整个文件都被注释，不能直接当可运行示例。建议先打开 `DebugListener`，用一条简单查询确认 `ToTdEngine` 渲染出的 SQL，再逐步叠加窗口语法。
:::

## 相关

- [支持的数据库](/guide/database)
- [链式操作](/usage/flex)
- [配置项总表](/reference/config)
