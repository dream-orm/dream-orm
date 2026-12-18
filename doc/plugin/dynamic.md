---
description: "DynamicInject 与 DynamicHandler 的方法签名、按时间分表示例与缓存注意事项。"
---

# 动态表名

`DynamicInject` 在编译阶段把 SQL 抽象树里的表名替换成运行时计算出的名字，常用于按时间/按业务分表。

## Handler 接口

`com.dream.mate.dynamic.inject.DynamicHandler` 无 default 方法：

```java
public interface DynamicHandler {
    boolean isDynamic(MethodInfo methodInfo, String table);
    String process(String table);
}
```

| 方法 | 说明 |
| --- | --- |
| `isDynamic(MethodInfo, String table)` | 是否对该表启用动态表名 |
| `process(String table)` | 返回实际表名 |

## 启用

```java
@Bean
public Inject[] injects() {
    return new Inject[]{new DynamicInject(new DynamicHandler() {
        @Override
        public boolean isDynamic(MethodInfo methodInfo, String table) {
            return "log".equals(table);
        }

        @Override
        public String process(String table) {
            return table + "_" + LocalDate.now().getYear();   // log → log_2026
        }
    })};
}
```

## 注意事项

- 表类上的 `@Table("log")` 仍然是「逻辑表名」，插件只改写最终 SQL 中的表名节点，实体映射不受影响。
- 升级日志中记录了「开启动态表名后缓存失效」：缓存索引是按 `tableSet` 建立的，表名动态变化会让命中与失效判断变复杂，使用缓存时需评估。
- 改写会保留数据库限定、`PARTITION`、别名和显式 `AS`，SELECT、UPDATE、DELETE 的主表与 JOIN 表采用同一替换规则。
- 与多租户、权限、逻辑删除、乐观锁同时启用时，`DefaultInjectFactory` 会先执行治理条件注入，再执行动态表名替换。

## 相关

- [插件启用方式](/plugin/)
- [缓存](/plugin/cache)
- [关键字转义](/plugin/transform)
